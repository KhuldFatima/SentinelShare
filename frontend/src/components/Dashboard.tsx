import { useState, type FormEvent } from 'react'
import Sidebar, { type Page } from './Sidebar'
import UploadSharePanel from './UploadSharePanel'
import AuthGate from './AuthGate'
import LinksManagerPanel from './LinksManagerPanel'
import '../styles/Dashboard.css'

export default function Dashboard({dark, toggle, home}: {dark:boolean, toggle:()=>void, home:()=>void}) {
  const token = new URLSearchParams(location.search).get('token') || ''
  const [page,setPage] = useState<Page>(token ? 'Receive a file' : 'Send a file')
  return <div className={'ds '+(dark?'night':'day')}>
    <Sidebar page={page} select={setPage} home={home}/>
    <main>
      <header><strong>FILE WORKSPACE</strong><button onClick={toggle}>{dark?'Light':'Dark'} mode</button></header>
      <h1>{page}</h1>
      <p>{page==='My links'?'See the links you created and revoke any you no longer want.':page==='Send a file'?'Choose who can open your file and how long the link lasts.':'Open a shared link and enter the password if one was set.'}</p>
      <section hidden={page==='Receive a file'}><AuthGate>
        <div hidden={page!=='Send a file'}><UploadSharePanel/></div>
        {page==='My links' && <LinksManagerPanel/>}
      </AuthGate></section>
      <section hidden={page!=='Receive a file'}><Receive token={token}/></section>
    </main>
  </div>
}

function Receive({token}:{token:string}) {
  const [busy,setBusy]=useState(false)
  const [message,setMessage]=useState('')
  async function download(e:FormEvent<HTMLFormElement>) {
    e.preventDefault()
    const data=new FormData(e.currentTarget)
    setBusy(true)
    setMessage('')
    try {
      const url=new URL(String(data.get('link')),location.origin)
      const id=url.searchParams.get('token')
      if(!id || url.origin!==location.origin) {setMessage('Paste a SentinelShare link from this site.');return}
      data.delete('link')
      const res=await fetch('/api/files/download/'+encodeURIComponent(id),{method:'POST',body:data})
      if(!res.ok || !res.headers.get('content-type')?.includes('octet-stream')) {
        setMessage('Download unavailable. Check the password, expiry and download limit.');return
      }
      const a=document.createElement('a')
      const disposition=res.headers.get('content-disposition') || ''
      const name=disposition.match(/filename\*=UTF-8''([^;]+)/i)?.[1]
      a.download=name?decodeURIComponent(name):disposition.match(/filename="([^"]+)"/i)?.[1] || 'download.bin'
      a.href=URL.createObjectURL(await res.blob())
      a.click()
      setTimeout(()=>URL.revokeObjectURL(a.href),60000)
      setMessage('Download requested. Check your browser’s downloads.')
    } catch {setMessage('Check the link and that Spring Boot is running.')}
    finally {setBusy(false)}
  }
  return <form onSubmit={download}>
    <label>Share link<input required name="link" defaultValue={token ? location.href : ''} placeholder="Paste your SentinelShare link here"/></label>
    <label>Password (if required)<input name="password" type="password" placeholder="Enter file password"/></label>
    <button className="start-btn" disabled={busy}>{busy?'Downloading…':'Download file'}</button>
    <div role="status">{message}</div>
  </form>
}
