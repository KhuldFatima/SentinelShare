import { useState, type FormEvent } from 'react'
import { Icon } from '../ui/icons'

export default function UploadSharePanel(){
  const [busy,setBusy]=useState(false)
  const [message,setMessage]=useState('')
  const [result,setResult]=useState<{link:string, expiry:string, name:string, limit:number}>()
  async function upload(e:FormEvent<HTMLFormElement>){
    e.preventDefault()
    const data=new FormData(e.currentTarget)
    const file=data.get('file')
    if(!(file instanceof File) || !file.size || file.size>10*1024*1024){
      setMessage('Choose a non-empty file up to 10 MB.');return
    }
    setBusy(true)
    setMessage('')
    try {
      const res=await fetch('/api/files/upload',{method:'POST',body:data})
      if(!res.ok){setMessage('Upload failed (HTTP '+res.status+'). Check the file and settings.');return}
      const info=await res.json()
      if(!info.token) throw Error()
      const url=new URL('/',location.origin)
      url.searchParams.set('token',info.token)
      setResult({link:url.href,expiry:new Date(info.expiresAt).toLocaleString(),name:file.name,limit:info.maxDownloads})
    } catch {setMessage('No valid upload response. Check Spring Boot and the Vite proxy.')}
    finally {setBusy(false)}
  }
  if(result) return <div className="ds-result">
    <strong>Link ready</strong><h2>{result.name}</h2>
    <p>Expires {result.expiry} · Download limit {result.limit}</p>
    <label>Share link<input readOnly value={result.link} onFocus={e=>e.target.select()}/></label>
    <button className="start-btn" onClick={async()=>{
      try {await navigator.clipboard.writeText(result.link);setMessage('Link copied.')}
      catch {setMessage('Select the link and press Ctrl+C.')}
    }}>Copy link</button>
    <button onClick={()=>{setResult(undefined);setMessage('')}}>Send another file</button>
    <div role="status">{message}</div>
  </div>
  return <form onSubmit={upload}>
    <label className="ds-file"><Icon name="upload" size={32}/>Choose a file · Up to 10 MB<input type="file" name="file" required/></label>
    <div className="ds-pair">
      <label>Expires in hours<input type="number" name="expiryHours" defaultValue={2} min={1} max={168} required/></label>
      <label>Download limit<input type="number" name="maxDownloads" defaultValue={1} min={1} max={100} required/></label>
    </div>
    <label>File password (optional)<input type="password" name="password" autoComplete="new-password" placeholder="Leave blank for link-only access"/></label>
    <button className="start-btn" disabled={busy}><Icon name="lock"/> {busy?'Uploading…':'Encrypt & create link'}</button>
    <div role="status">{message}</div>
  </form>
}
