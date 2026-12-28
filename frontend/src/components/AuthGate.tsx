import { useEffect, useState, type FormEvent, type ReactNode } from 'react'
import { currentUser, login, logout, register, type User } from '../api/authApi'

/** Shows its children only to a logged-in user. */
export default function AuthGate({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>()
  const [creating, setCreating] = useState(false)
  const [busy, setBusy] = useState(false)
  const [message, setMessage] = useState('')

  useEffect(() => {
    currentUser().then(setUser).catch(() => {
      setUser(null)
      setMessage('Cannot reach the server. Is Spring Boot running?')
    })
  }, [])

  async function submit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    const form = e.currentTarget
    const data = new FormData(form)
    setBusy(true)
    setMessage('')
    try {
      if (creating) await register(data)
      setUser(await login(data))
    } catch (error) {
      setMessage((error as Error).message)
      const password = form.elements.namedItem('password') as HTMLInputElement
      password.value = '' // do not keep the password on screen
    } finally {
      setBusy(false)
    }
  }

  async function signOut() {
    try {
      await logout()
      setUser(null)
      setCreating(false)
      setMessage('')
    } catch (error) {
      setMessage((error as Error).message)
    }
  }

  if (user === undefined) return <p>Checking your session…</p>

  if (user) return <>
    <div className="ds-userbar">
  <div className="ds-user-info">
    <div className="ds-avatar">
      {user.username.charAt(0).toUpperCase()}
    </div>
    <div>
      <small>Signed in as</small>
      <div className="ds-username">{user.username}</div>
    </div>
  </div>

  <button
    type="button"
    className="ds-logout"
    onClick={signOut}
  >
    Log out
  </button>
</div>
    <div role="status">{message}</div>
    {children}
  </>

  return <form onSubmit={submit}>
    <h2>{creating ? 'Create an account' : 'Log in to send files'}</h2>
    <label>Username<input name="username" required minLength={3} maxLength={30} autoComplete="username" /></label>
    <label>Password<input name="password" type="password" required minLength={creating ? 8 : 1} maxLength={128}
      autoComplete={creating ? 'new-password' : 'current-password'} /></label>
    <button className="start-btn" disabled={busy}>{busy ? 'Please wait…' : creating ? 'Register' : 'Log in'}</button>
    <button type="button" onClick={() => { setCreating(!creating); setMessage('') }}>
      {creating ? 'I already have an account' : 'Create a new account'}
    </button>
    <div role="status">{message}</div>
  </form>
}
