import { useEffect, useState, type FormEvent, type ReactNode } from 'react'
import { currentUser, login, logout, register, type User } from '../api/authApi'
import { Icon } from '../ui/icons'

export default function AuthGate({ children, onAdmin }: { children: ReactNode; onAdmin: (admin: boolean) => void }) {
  const [user, setUser] = useState<User | null>()
  const [creating, setCreating] = useState(false)
  const [busy, setBusy] = useState(false)
  const [message, setMessage] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [showConfirm, setShowConfirm] = useState(false)

  useEffect(() => {
    let active = true
    currentUser().then(account => {
      if (!active) return
      setUser(account)
      onAdmin(account?.role === 'ADMIN')
    }).catch(() => {
      if (!active) return
      onAdmin(false)
      setUser(null)
      setMessage('Unable to connect to the server.')
    })
    return () => { active = false }
  }, [onAdmin])

  async function submit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()

    if (busy) return

    const form = e.currentTarget
    const data = new FormData(form)

    const password = String(data.get('password') ?? '')
    const confirmPassword = String(data.get('confirmPassword') ?? '')

    setMessage('')

    if (creating && password !== confirmPassword) {
      setMessage('Passwords do not match. Please try again.')
      return
    }

    data.delete('confirmPassword')
    setBusy(true)

    try {
      if (creating) await register(data)

      const account = await login(data)
      setUser(account)
      onAdmin(account.role === 'ADMIN')
      setShowPassword(false)
      setShowConfirm(false)

    } catch (error) {
      setMessage(
        error instanceof Error
          ? error.message
          : 'Something went wrong. Please try again.'
      )

      const passwordInput = form.elements.namedItem(
        'password'
      ) as HTMLInputElement

      passwordInput.value = ''

      const confirmInput = form.elements.namedItem(
        'confirmPassword'
      ) as HTMLInputElement | null

      if (confirmInput) confirmInput.value = ''

      setShowPassword(false)
      setShowConfirm(false)

    } finally {
      setBusy(false)
    }
  }

  async function signOut() {
    setBusy(true)

    try {
      await logout()
      onAdmin(false)
      setUser(null)
      setCreating(false)
      setMessage('')
      setShowPassword(false)
      setShowConfirm(false)

    } catch (error) {
      setMessage(
        error instanceof Error
          ? error.message
          : 'Unable to log out.'
      )

    } finally {
      setBusy(false)
    }
  }

  function switchMode() {
    setCreating(!creating)
    setMessage('')
    setShowPassword(false)
    setShowConfirm(false)
  }

  if (user === undefined) {
    return <p>Checking your session…</p>
  }

  if (user) return (
    <>
      <div className="ds-userbar">

        <div className="ds-user-info">
          <div className="ds-avatar">
            {user.username.charAt(0).toUpperCase()}
          </div>

          <div>
            <small>Signed in as</small>

            <div className="ds-username">
              {user.username}
            </div>
          </div>
        </div>

        <button
          type="button"
          className="ds-logout"
          onClick={signOut}
          disabled={busy}
        >
          {busy ? 'Logging out…' : 'Log out'}
        </button>

      </div>

      {message && (
        <div className="ds-error" role="alert">
          {message}
        </div>
      )}

      {children}
    </>
  )

  return (
    <form
      key={creating ? 'register' : 'login'}
      className="ds-auth-form"
      onSubmit={submit}
    >

      <div className="ds-auth-heading">
        <h2>
          {creating ? 'Create an account' : 'Welcome back'}
        </h2>

        <p>
          {creating
            ? 'Create your account to start sharing files securely.'
            : 'Log in to access your secure workspace.'}
        </p>
      </div>

      <label>
        Username

        <input
          name="username"
          required
          minLength={3}
          maxLength={30}
          autoComplete="username"
          placeholder={
            creating
              ? 'Choose a username'
              : 'Enter your username'
          }
          disabled={busy}
        />

        {creating && (
          <small className="ds-auth-hint">
            3–30 characters. Letters, numbers and underscores only.
          </small>
        )}
      </label>

      <div className="ds-auth-passwords">

        <div className="ds-auth-field">

          <label htmlFor="auth-password">
            Password
          </label>

          <div className="ds-password-wrapper">

            <input
              id="auth-password"
              name="password"
              type={showPassword ? 'text' : 'password'}
              required
              minLength={creating ? 8 : 1}
              maxLength={128}
              autoComplete={
                creating ? 'new-password' : 'current-password'
              }
              placeholder={
                creating
                  ? 'Create a password'
                  : 'Enter your password'
              }
              disabled={busy}
            />

            <button
              type="button"
              className="ds-password-toggle"
              onClick={() => setShowPassword(!showPassword)}
              aria-label={
                showPassword ? 'Hide password' : 'Show password'
              }
              title={
                showPassword ? 'Hide password' : 'Show password'
              }
              disabled={busy}
              style={{
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                width: '36px',
                height: '36px',
                padding: 0,
                right: '10px',
                color: 'var(--sub)'
              }}
            >
              <Icon
                name={showPassword ? 'eyeOff' : 'eye'}
                size={20}
              />
            </button>

          </div>
        </div>

        {creating && (
          <div className="ds-auth-field">

            <label htmlFor="auth-confirm">
              Confirm password
            </label>

            <div className="ds-password-wrapper">

              <input
                id="auth-confirm"
                name="confirmPassword"
                type={showConfirm ? 'text' : 'password'}
                required
                minLength={8}
                maxLength={128}
                autoComplete="new-password"
                placeholder="Re-enter password"
                disabled={busy}
              />

              <button
                type="button"
                className="ds-password-toggle"
                onClick={() => setShowConfirm(!showConfirm)}
                aria-label={
                  showConfirm
                    ? 'Hide confirmation password'
                    : 'Show confirmation password'
                }
                title={
                  showConfirm ? 'Hide password' : 'Show password'
                }
                disabled={busy}
                style={{
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  width: '36px',
                  height: '36px',
                  padding: 0,
                  right: '10px',
                  color: 'var(--sub)'
                }}
              >
                <Icon
                  name={showConfirm ? 'eyeOff' : 'eye'}
                  size={20}
                />
              </button>

            </div>
          </div>
        )}

      </div>

      {creating && (
        <small className="ds-auth-hint">
          Password must contain between 8 and 128 characters.
        </small>
      )}

      {message && (
        <div className="ds-error" role="alert">
          {message}
        </div>
      )}

      <button
        type="submit"
        className="start-btn"
        disabled={busy}
      >
        {busy
          ? 'Please wait…'
          : creating
            ? 'Create account'
            : 'Log in'}
      </button>

      <div className="ds-auth-switch">

        <span>
          {creating
            ? 'Already have an account?'
            : "Don't have an account?"}
        </span>

        <button
          type="button"
          onClick={switchMode}
          disabled={busy}
        >
          {creating ? 'Log in' : 'Create account'}
        </button>

      </div>

    </form>
  )
}