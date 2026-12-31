import { useCallback, useRef, useEffect, useState } from 'react'

type Link = {
  token: string
  fileName: string
  status: string
  expiresAt: string
  downloadsLeft: number
}

export default function LinksManagerPanel() {
  const [links, setLinks] = useState<Link[]>()
  const [message, setMessage] = useState('')
  const [success, setSuccess] = useState(false)
  const [copied, setCopied] = useState('')
  const [loading, setLoading] = useState(true)

  function notify(text: string, ok = false) {
    setMessage(text)
    setSuccess(ok)
  }

  const request = useRef({ version: 0 })
  const load = useCallback(async () => {
    const id = ++request.current.version

    try {
      const res = await fetch('/api/files/mine')

      if (id !== request.current.version) return
      if (res.status === 401) {
        setLinks(undefined)
        notify('Session expired. Please log in again.')
        return
      }

      if (!res.ok) throw Error()

      const data = await res.json()
      if (id === request.current.version) setLinks(data)
    } catch {
      if (id !== request.current.version) return
      notify('Could not load your links. Please try again.')
    } finally {
      if (id === request.current.version) setLoading(false)
    }
  }, [])

  useEffect(() => {
    const tracker = request.current
    async function initialLoad() { await load() }
    void initialLoad()
    return () => { tracker.version++ }
  }, [load])

  async function revoke(link: Link) {
    if (!window.confirm(
      `Revoke the link for "${link.fileName}"? This cannot be undone.`
    )) return

    setMessage('')

    try {
      const res = await fetch(
        `/api/files/${encodeURIComponent(link.token)}/destroy`,
        { method: 'DELETE' }
      )

      if (res.ok) {
        notify('Link revoked successfully.', true)
      } else {
        notify(`Could not revoke link (HTTP ${res.status}).`)
      }

      setLoading(true)
      await load()
    } catch {
      notify('Could not reach the server.')
    }
  }

  async function copy(token: string) {
    try {
      const url = new URL('/', location.origin)
      url.searchParams.set('token', token)

      await navigator.clipboard.writeText(url.href)

      setCopied(token)
      notify('Link copied to clipboard!', true)

      setTimeout(() => {
        setCopied(current => current === token ? '' : current)
      }, 2000)

    } catch {
      notify('Copying was blocked by the browser.')
    }
  }

  return (
    <div className="links-panel">

      <div className="links-toolbar">
        <div>
          <h3>Your shared files</h3>
          <span>
            {links
              ? `${links.length} total · ${
                  links.filter(link => link.status === 'ACTIVE').length
                } active`
              : 'Checking your links…'}
          </span>
        </div>

        <button
          type="button"
          className="links-refresh"
          disabled={loading}
          onClick={() => {
            setMessage('')
            setLoading(true)
            void load()
          }}
        >
          {loading ? 'Refreshing…' : '↻ Refresh'}
        </button>
      </div>

      {message && (
        <div
          role="status"
          className={success ? 'ds-success' : 'ds-error'}
        >
          {success ? '✓ ' : '⚠ '}
          {message}
        </div>
      )}

      {links?.length === 0 && (
        <div className="links-empty">
          <h3>No shared files yet</h3>
          <p>Your shared files will appear here.</p>
        </div>
      )}

      {links?.map(link => (
        <article className="link-card" key={link.token}>

          <div className="link-card-header">
            <h2>{link.fileName}</h2>

            <span
              className={`link-badge ${
                link.status === 'ACTIVE'
                  ? 'badge-active'
                  : link.status === 'DESTROYED'
                    ? 'badge-destroyed'
                    : 'badge-expired'
              }`}
            >
              {link.status}
            </span>
          </div>

          <div className="link-details">

            <div>
              <small>Downloads remaining</small>
              <div className="link-value">
                {link.status === 'ACTIVE'
                  ? link.downloadsLeft
                  : 'Unavailable'}
              </div>
            </div>

            <div>
              <small>Scheduled expiry</small>
              <div className="link-value">
                {new Date(link.expiresAt).toLocaleString(
                  'en-GB',
                  {
                    day: 'numeric',
                    month: 'short',
                    year: 'numeric',
                    hour: '2-digit',
                    minute: '2-digit',
                    hour12: true
                  }
                )}
              </div>
            </div>

          </div>

          {link.status === 'ACTIVE' && (
            <div className="link-actions">

              <button
                type="button"
                className="link-copy"
                onClick={() => void copy(link.token)}
              >
                {copied === link.token ? '✓ Copied!' : 'Copy link'}
              </button>

              <button
                type="button"
                className="link-revoke"
                onClick={() => void revoke(link)}
              >
                Revoke
              </button>

            </div>
          )}

        </article>
      ))}

    </div>
  )
}