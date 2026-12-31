import { Icon } from '../ui/icons'
export type Page = 'Send a file' | 'My links' | 'Receive a file' | 'Audit & Alerts'
export default function Sidebar({page, select, home, admin}: {
  admin: boolean, page: Page, select: (page: Page) => void, home: () => void
}) {
  return <nav aria-label="Workspace">
    <button className="ds-brand" onClick={home}><Icon name="shield" size={27}/> SentinelShare</button>
    {(['Send a file','My links','Receive a file'] as const).map(item =>
      <button key={item} aria-current={page === item ? 'page' : undefined} onClick={() => select(item)}>
        <Icon name={item === 'Send a file' ? 'upload' : item === 'My links' ? 'link' : 'download'}/>{item}
      </button>)}
    {admin && (
      <button type="button" aria-current={page === 'Audit & Alerts' ? 'page' : undefined}
        onClick={() => select('Audit & Alerts')}>
        <Icon name="activity"/> Audit &amp; Alerts
      </button>
    )}
    <button onClick={home}>← Welcome page</button>
  </nav>
}
