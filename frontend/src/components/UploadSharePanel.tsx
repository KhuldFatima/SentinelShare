import { useState, type FormEvent } from 'react'
import { Icon } from '../ui/icons'

export default function UploadSharePanel() {
  const [busy, setBusy] = useState(false)
  const [progress, setProgress] = useState(0)
  const [message, setMessage] = useState('')
  const [copied, setCopied] = useState(false)
  const [success, setSuccess] = useState(false)

  const [result, setResult] = useState<{
    link: string
    expiry: string
    name: string
    limit: number
  }>()

  function notify(text: string, ok = false) {
    setMessage(text)
    setSuccess(ok)
  }

  function upload(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    if (busy) return

    const data = new FormData(e.currentTarget)
    const file = data.get('file')

    if (!(file instanceof File) || !file.size) {
      notify('Please select a non-empty file.')
      return
    }

    if (file.size > 10 * 1024 * 1024) {
      notify('File size exceeds the 10 MB limit.')
      return
    }

    setBusy(true)
    setProgress(0)
    setMessage('')
    setCopied(false)

    const xhr = new XMLHttpRequest()

    xhr.open('POST', '/api/files/upload')
    xhr.responseType = 'json'
    xhr.timeout = 120000

    xhr.upload.onprogress = (event) => {
      if (event.lengthComputable) {
        setProgress(Math.floor(
          (event.loaded / event.total) * 100
        ))
      }
    }

    xhr.onload = () => {
      if (xhr.status < 200 || xhr.status >= 300) {
        notify('Upload failed. Check your file and settings.')
        return
      }

      const info = xhr.response

      if (!info?.token) {
        notify('Invalid server response. Please try again.')
        return
      }

      const url = new URL('/', location.origin)
      url.searchParams.set('token', info.token)

      setResult({
        link: url.href,
        expiry: new Date(info.expiresAt).toLocaleString(),
        name: file.name,
        limit: info.maxDownloads
      })

      notify('File uploaded successfully!', true)
    }

    xhr.onerror = () => {
      notify('Unable to connect to the server.')
    }

    xhr.ontimeout = () => {
      notify('Upload timed out. Please try again.')
    }

    xhr.onloadend = () => {
      setBusy(false)
    }

    xhr.send(data)
  }

  async function copyLink() {
    if (!result) return

    try {
      await navigator.clipboard.writeText(result.link)
      setCopied(true)
      notify('Link copied to clipboard!', true)
    } catch {
      setCopied(false)
      notify('Select the link and press Ctrl+C.')
    }
  }

  function resetForm() {
    setResult(undefined)
    setMessage('')
    setProgress(0)
    setCopied(false)
    setSuccess(false)
  }

  const notification = message && (
    <div
      role="status"
      className={success ? 'ds-success' : 'ds-error'}
    >
      {success ? '✓ ' : '⚠ '} {message}
    </div>
  )

  if (result) return (
    <div className="ds-result">
      <strong>Link ready</strong>

      <h2>{result.name}</h2>

      <p>
        Expires {result.expiry} · Download limit {result.limit}
      </p>

      <label>
        Share link
        <input
          readOnly
          value={result.link}
          onFocus={e => e.target.select()}
        />
      </label>

      <button className="start-btn" onClick={copyLink}>
        {copied ? '✓ Copied!' : 'Copy link'}
      </button>

      <button onClick={resetForm}>
        Send another file
      </button>

      {notification}
    </div>
  )

  return (
    <form onSubmit={upload}>

      <label className="ds-file">
        <Icon name="upload" size={32} />
        Choose a file · Up to 10 MB
        <input
          type="file"
          name="file"
          disabled={busy}
          required
        />
      </label>

      <div className="ds-pair">
        <label>
          Expires in hours
          <input
            type="number"
            name="expiryHours"
            defaultValue={2}
            min={1}
            max={168}
            disabled={busy}
            required
          />
        </label>

        <label>
          Download limit
          <input
            type="number"
            name="maxDownloads"
            defaultValue={1}
            min={1}
            max={100}
            disabled={busy}
            required
          />
        </label>
      </div>

      <label>
        File password (optional)
        <input
          type="password"
          name="password"
          autoComplete="new-password"
          placeholder="Leave blank for link-only access"
          disabled={busy}
        />
      </label>

      {busy && (
        <div className="ds-progress">
          <div className="ds-progress-text">
            <span>
              {progress === 100 ? 'Processing file…' : 'Uploading…'}
            </span>
            <span>{progress}%</span>
          </div>

          <div
            className="ds-progress-track"
            role="progressbar"
            aria-label="File upload"
            aria-valuenow={progress}
            aria-valuemin={0}
            aria-valuemax={100}
          >
            <div
              className="ds-progress-fill"
              style={{ width: `${progress}%` }}
            />
          </div>
        </div>
      )}

      <button className="start-btn" disabled={busy}>
        <Icon name="lock" />
        {busy ? 'Please wait…' : 'Encrypt & create link'}
      </button>

      {notification}
    </form>
  )
}