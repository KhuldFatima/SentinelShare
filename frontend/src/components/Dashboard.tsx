import { AuditTrailPanel } from './AuditTrailPanel'
import { useCallback, useState } from 'react'
import Sidebar, { type Page } from './Sidebar'
import UploadSharePanel from './UploadSharePanel'
import AuthGate from './AuthGate'
import LinksManagerPanel from './LinksManagerPanel'
import RecipientView from './RecipientView'
import '../styles/Dashboard.css'

type DashboardProps = {
  dark: boolean
  toggle: () => void
  home: () => void
}

export default function Dashboard({
  dark,
  toggle,
  home
}: DashboardProps) {

  const token =
    new URLSearchParams(location.search).get('token') || ''

  const [page, setPage] = useState<Page>(
    token ? 'Receive a file' : 'Send a file'
  )

  const [admin, setAdmin] = useState(false)
  const onAdmin = useCallback((allowed: boolean) => {
    setAdmin(allowed)
    if (!allowed) setPage(old => old === 'Audit & Alerts' ? 'Send a file' : old)
  }, [])

  return (
    <div className={'ds ' + (dark ? 'night' : 'day')}>

      <Sidebar admin={admin}
        page={page}
        select={setPage}
        home={home}
      />

      <main>

        <header>

          <strong>FILE WORKSPACE</strong>

          <button
            type="button"
            className="ds-theme-toggle"
            onClick={toggle}
            aria-label={
              dark
                ? 'Switch to light mode'
                : 'Switch to dark mode'
            }
            title={dark ? 'Light mode' : 'Dark mode'}
            style={{
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              width: '46px',
              height: '46px',
              padding: 0,
              borderRadius: '50%',
              background: dark
                ? '#223451'
                : 'rgba(255,255,255,0.85)',
              color: dark ? '#facc74' : '#4956c5',
              border: '1px solid var(--edge)',
              cursor: 'pointer',
              boxShadow: '0 4px 14px rgba(35,45,100,0.07)',
              transition: 'background 0.25s ease, color 0.25s ease'
            }}
          >

            <svg
              width="22"
              height="22"
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              strokeWidth="1.8"
              strokeLinecap="round"
              strokeLinejoin="round"
              aria-hidden="true"
            >

              {dark ? (
                <>
                  <circle cx="12" cy="12" r="4" />

                  <path
                    d="M12 2v2
                    M12 20v2
                    M4.93 4.93l1.42 1.42
                    M17.65 17.65l1.42 1.42
                    M2 12h2
                    M20 12h2
                    M4.93 19.07l1.42-1.42
                    M17.65 6.35l1.42-1.42"
                  />
                </>
              ) : (
                <path
                  d="M20.9 13.35A9 9 0 0 1
                  10.65 3.1a9 9 0 1 0
                  10.25 10.25Z"
                />
              )}

            </svg>

          </button>

        </header>

        <h1>{page}</h1>

        <p>
          {page === 'Audit & Alerts' ? 'Review file activity and security alerts.' : page === 'My links'
            ? 'See the links you created and revoke any you no longer want.'
            : page === 'Send a file'
              ? 'Choose who can open your file and how long the link lasts.'
              : 'Open a shared link and enter the password if one was set.'}
        </p>

        <section hidden={page === 'Receive a file'}>

          <AuthGate onAdmin={onAdmin}>

            <div hidden={page !== 'Send a file'}>
              <UploadSharePanel />
            </div>

            {page === 'My links' && (
              <LinksManagerPanel />
            )}

            {admin && page === 'Audit & Alerts' && (
              <div style={{ overflowX: 'auto', maxWidth: '100%' }}>
                <AuditTrailPanel />
              </div>
            )}
          </AuthGate>

        </section>

        <section hidden={page !== 'Receive a file'}>
          <RecipientView token={token} />
        </section>

      </main>

    </div>
  )
}