import { useState } from 'react'
import { Icon } from './ui/icons'
import './index.css'

function App() {

  const [darkMode, setDarkMode] = useState(
    () => localStorage.getItem('theme') === 'dark'
  )

  function toggleTheme() {
    const newMode = !darkMode
    setDarkMode(newMode)

    localStorage.setItem(
      'theme',
      newMode ? 'dark' : 'light'
    )
  }

  return (
    <main className={`welcome ${darkMode ? 'dark' : 'light'}`}>

      <button
        className="theme-toggle"
        onClick={toggleTheme}
        aria-label="Toggle theme"
      >
        {darkMode ? '☀️' : '🌙'}
      </button>

      <div className="welcome-card">

        <div className="brand-icon">
          <Icon name="shield" size={48} />
        </div>

        <h1 className="brand-title">
          SentinelShare
        </h1>

        <div className="subtitle">
          SECURE FILE TRANSFER
        </div>

        <p className="description">
          Share with confidence.
          <br />
          Stay in control of every file.
        </p>

        <button className="start-btn">
          Get Started →
        </button>

        <div className="features">
          AES-256-GCM &nbsp; • &nbsp;
          SHA-256 &nbsp; • &nbsp;
          Audit Logging
        </div>

      </div>

    </main>
  )
}

export default App