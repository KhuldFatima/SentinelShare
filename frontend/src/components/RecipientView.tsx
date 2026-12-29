import { useState, type FormEvent } from 'react'

const errors: Record<number, string> = {
  401: 'Wrong or missing password.',
  404: 'This link is not valid. Check that you copied all of it.',
  410: 'This link has expired, been used up or been revoked.',
}

/** Recipients need no account: paste or open a link, then download. */
export default function RecipientView({ token }: { token: string }) {
  const [busy, setBusy] = useState(false)
  const [message, setMessage] = useState('')

  async function download(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    const form = e.currentTarget
    const data = new FormData(form)
    setMessage('')

    let id: string | null = null
    try {
      const url = new URL(String(data.get('link')), location.origin)
      if (url.origin === location.origin) id = url.searchParams.get('token')
    } catch { /* not a URL: handled below */ }
    if (!id) { setMessage('Paste a SentinelShare link from this site.'); return }
    data.delete('link')

    setBusy(true)
    try {
      const res = await fetch('/api/files/download/' + encodeURIComponent(id), { method: 'POST', body: data })
      if (!res.ok || !res.headers.get('content-type')?.includes('octet-stream')) {
        setMessage(errors[res.status] ?? 'The server could not deliver the file. Try again later.')
        return
      }
      const disposition = res.headers.get('content-disposition') || ''
      const encoded = disposition.match(/filename\*=UTF-8''([^;]+)/i)?.[1]
      const a = document.createElement('a')
      a.download = encoded ? decodeURIComponent(encoded)
        : disposition.match(/filename="([^"]+)"/i)?.[1] || 'download.bin'
      a.href = URL.createObjectURL(await res.blob())
      a.click()
      setTimeout(() => URL.revokeObjectURL(a.href), 60000)
      setMessage('Download started. Check your browser’s downloads.')
      const password = form.elements.namedItem('password') as HTMLInputElement
      password.value = ''
    } catch {
      setMessage('Cannot reach the server.')
    } finally {
      setBusy(false)
    }
  }

  return <form onSubmit={download}>
    <label>Share link<input required name="link" defaultValue={token ? location.href : ''} placeholder="Paste your SentinelShare link here" /></label>
    <label>Password (if required)<input
  name="password"
  type="password"
  autoComplete="off"
  placeholder="Enter your password"
/></label>
    <button className="start-btn" disabled={busy}>{busy ? 'Downloading…' : 'Download file'}</button>
    <div role="status">{message}</div>
  </form>
}
