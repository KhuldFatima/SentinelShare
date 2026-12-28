import { useCallback, useEffect, useState } from 'react'

type Link = { token: string; fileName: string; status: string; expiresAt: string; downloadsLeft: number }

export default function LinksManagerPanel() {
  const [links, setLinks] = useState<Link[]>()
  const [message, setMessage] = useState('')

  const load = useCallback(async () => {
    try {
      const res = await fetch('/api/files/mine')
      if (res.status === 401) { setMessage('Your session ended. Refresh the page and log in.'); return }
      if (!res.ok) throw Error()
      setLinks(await res.json())
    } catch { setMessage('Could not load your links. Is Spring Boot running?') }
  }, [])

  useEffect(() => { void load() }, [load])

  async function revoke(link: Link) {
    if (!window.confirm(`Revoke the link for "${link.fileName}"? This cannot be undone.`)) return
    setMessage('')
    try {
      const res = await fetch(`/api/files/${encodeURIComponent(link.token)}/destroy`, { method: 'DELETE' })
      setMessage(res.ok ? 'Link revoked.' : `Could not revoke (HTTP ${res.status}).`)
      await load()
    } catch { setMessage('Could not reach the server.') }
  }

  async function copy(token: string) {
    try {
      await navigator.clipboard.writeText(`${location.origin}/?token=${token}`)
      setMessage('Link copied.')
    } catch { setMessage('Copying was blocked by the browser.') }
  }

  return <div className="ds-result">
    <button type="button" onClick={() => { setMessage(''); void load() }}>Refresh</button>
    <div role="status">{message}</div>
    {links?.length === 0 && <p>You have not created any links yet.</p>}
    {links?.map(link => <div className="ds-result" key={link.token}>
      <h2>{link.fileName}</h2>
      <p>{link.status} · {link.downloadsLeft} download(s) left · Expires {new Date(link.expiresAt).toLocaleString()}</p>
      {link.status === 'ACTIVE' && <>
        <button type="button" onClick={() => void copy(link.token)}>Copy link</button>
        <button type="button" onClick={() => void revoke(link)}>Revoke</button>
      </>}
    </div>)}
  </div>
}
