import { useState } from 'react'
import Sidebar, { type Page } from './Sidebar'
import UploadSharePanel from './UploadSharePanel'
import AuthGate from './AuthGate'
import LinksManagerPanel from './LinksManagerPanel'
import RecipientView from './RecipientView'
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
      <section hidden={page!=='Receive a file'}><RecipientView token={token}/></section>
    </main>
  </div>
}
