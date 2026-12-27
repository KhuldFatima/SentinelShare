import { Icon } from '../ui/icons'
export type Page = 'Send a file' | 'Receive a file'
export default function Sidebar({page, select, home}: {
  page: Page, select: (page: Page) => void, home: () => void
}) {
  return <nav aria-label="Workspace">
    <button className="ds-brand" onClick={home}><Icon name="shield" size={27}/> SentinelShare</button>
    {(['Send a file','Receive a file'] as const).map(item =>
      <button key={item} aria-current={page === item ? 'page' : undefined} onClick={() => select(item)}>
        <Icon name={item === 'Send a file' ? 'upload' : 'download'}/>{item}
      </button>)}
    <button onClick={home}>← Welcome page</button>
  </nav>
}
