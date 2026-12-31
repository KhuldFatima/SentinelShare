import { useRef, useState, type FormEvent } from 'react'
import { Icon } from '../ui/icons'

const errors: Record<number, string> = {
  401: 'Incorrect or missing password. Please try again.',
  404: 'Invalid share link. Please check your link.',
  410: 'This link has expired, been revoked or reached its download limit.',
}

export default function RecipientView({
  token
}: {
  token: string
}) {
  const [busy, setBusy] = useState(false)
  const [message, setMessage] = useState('')
  const [success, setSuccess] = useState(false)
  const [showPassword, setShowPassword] = useState(false)

  const passwordRef = useRef<HTMLInputElement>(null)

  function notify(text: string, ok = false) {
    setMessage(text)
    setSuccess(ok)
  }

  function clearPassword() {
    if (passwordRef.current) {
      passwordRef.current.value = ''
    }

    setShowPassword(false)
  }

  async function download(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()

    if (busy) return

    const form = e.currentTarget
    const data = new FormData(form)

    setMessage('')
    setSuccess(false)

    let id: string | null = null

    try {
      const url = new URL(
        String(data.get('link')).trim(),
        location.origin
      )

      if (url.origin === location.origin) {
        id = url.searchParams.get('token')
      }
    } catch {
      id = null
    }

    if (!id) {
      notify('Please enter a valid SentinelShare link.')
      return
    }

    data.delete('link')
    setBusy(true)

    try {
      const res = await fetch(
        '/api/files/download/' + encodeURIComponent(id),
        {
          method: 'POST',
          body: data
        }
      )

      if (!res.ok) {
        notify(
          errors[res.status] ??
          'Unable to download the file. Please try again.'
        )

        clearPassword()

        if (res.status === 401) {
          passwordRef.current?.focus()
        }

        return
      }

      if (
        !res.headers
          .get('content-type')
          ?.includes('octet-stream')
      ) {
        notify('Invalid file response from the server.')
        clearPassword()
        return
      }

      const disposition =
        res.headers.get('content-disposition') || ''

      const encoded = disposition.match(
        /filename\*=UTF-8''([^;]+)/i
      )?.[1]

      const a = document.createElement('a')

      a.download = encoded
        ? decodeURIComponent(encoded)
        : disposition.match(/filename="([^"]+)"/i)?.[1]
          || 'download.bin'

      a.href = URL.createObjectURL(await res.blob())

      a.click()

      setTimeout(() => {
        URL.revokeObjectURL(a.href)
      }, 60000)

      clearPassword()

      notify(
        'Download started. Check your browser’s downloads.',
        true
      )

    } catch {
      notify('Unable to connect to the server.')
      clearPassword()
    } finally {
      setBusy(false)
    }
  }

  return (
    <form onSubmit={download}>

      <label>
        Share link

        <input
          required
          name="link"
          defaultValue={token ? location.href : ''}
          placeholder="Paste your SentinelShare link here"
          readOnly={busy}
          onChange={() => {
            setMessage('')
            clearPassword()
          }}
        />
      </label>

      <div className="ds-auth-field">

        <label htmlFor="receive-password">
          Password (if required)
        </label>

        <div className="ds-password-wrapper">

          <input
            id="receive-password"
            ref={passwordRef}
            name="password"
            type={showPassword ? 'text' : 'password'}
            autoComplete="off"
            placeholder="Enter your password"
            readOnly={busy}
            onChange={() => setMessage('')}
            style={{ paddingRight: '50px' }}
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

      <button
        type="submit"
        className="start-btn"
        disabled={busy}
      >
        <Icon name="download" size={18} />

        {busy ? 'Downloading…' : 'Download file'}
      </button>

      {message && (
        <div
          role={success ? 'status' : 'alert'}
          className={success ? 'ds-success' : 'ds-error'}
          style={{ gridColumn: '1 / -1' }}
        >
          {success ? '✓ ' : '⚠ '} {message}
        </div>
      )}

    </form>
  )
}