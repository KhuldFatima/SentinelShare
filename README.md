# SentinelShare

**Encrypted file sharing with expiring links, download limits and an audit trail.**

[Quick start](#quick-start) · [Admin access](#admin-access) · [Security model](#security-model) · [Testing](#testing) · [Source code](#source-code)

SentinelShare lets a sender decide how long a file stays available and how many times it can be downloaded. Recipients open a link without creating an account. Administrators can review file activity and investigate unusual access patterns.

## A one-time transfer

Suppose you need to send a document that should be available for two hours and downloaded only once.

1. Sign in and open **Send a file**. Choose a file up to 10 MB.
2. Set **Expires in hours** to `2` and **Download limit** to `1`. Add a file password if needed.
3. Choose **Encrypt & create link**. Share the link with the recipient and send the password through a separate channel.
4. The recipient opens the link, enters the password if prompted and downloads the file.

The first successful download closes the link. If nobody downloads the file, access expires after two hours. The sender can revoke it earlier from **My links**.

## Workspace

| View | Who can use it | What it does |
| --- | --- | --- |
| Send a file | Signed-in users | Encrypt an upload and set access limits |
| My links | File owner | Review expiry, check remaining downloads and revoke access |
| Receive a file | Anyone with a valid link | Download a file after any required password check |
| Audit & Alerts | Administrators | Filter events, review LogSentinel alerts and export CSV or TXT reports |

LogSentinel flags repeated access failures, successful downloads after earlier failures and activity outside configured hours. Administrators can use the token reference to follow related events across the audit trail.

## Quick start

The React 19 and TypeScript frontend runs on Vite. The Java 17 backend uses Spring Boot 4.2 and a file-backed H2 database. The Maven wrapper is included.

**Prerequisites** — Git, JDK 17, Node.js 22.12+ and npm. The commands below use Windows PowerShell.

### 1. Start the backend

```powershell
git clone https://github.com/KhuldFatima/SentinelShare.git
Set-Location SentinelShare\sentinelshare
.\mvnw.cmd spring-boot:run
```

For an administrator account on first launch, follow [Admin access](#admin-access) before running the last command.

### 2. Start the frontend

Open a second terminal in the repository root, where the `frontend` and `sentinelshare` folders sit side by side.

```powershell
npm.cmd --prefix frontend ci
npm.cmd --prefix frontend run dev
```

Open **[localhost:5173](http://localhost:5173/)** and keep both terminals running. Vite forwards `/api` requests to Spring Boot on port `8080`.

> **Local demo tip** — Open a generated link in a private window on the same computer to try the recipient flow without the sender's session. A link containing `localhost` points to the device that opens it.

## Admin access

To create the initial `admin` account, stop the backend if it is running. In the `sentinelshare` backend folder, start it with a unique password supplied at the prompt.

```powershell
$secret = Read-Host "Choose an admin password" -AsSecureString
try {
    $env:SENTINEL_ADMIN_PASSWORD = [System.Net.NetworkCredential]::new("", $secret).Password
    .\mvnw.cmd spring-boot:run
} finally {
    Remove-Item Env:SENTINEL_ADMIN_PASSWORD -ErrorAction SilentlyContinue
    $secret.Dispose()
}
```

Sign in as `admin` and open **Audit & Alerts**. This setting creates the account on first use. Changing it later does not reset an existing administrator password.

## Security model

| Control | Implementation |
| --- | --- |
| File encryption | AES-GCM with a per-file key protected by a master key |
| File integrity | SHA-256 verification during download |
| Account passwords | Salted PBKDF2-HMAC-SHA256 hashes |
| Access lifetime | Expiry, download limits, owner revocation and cleanup retries |
| Audit history | File events and access decisions linked by token reference |

**Scope and limitations.** SentinelShare is a local academic application. Encryption takes place on the server, which handles plaintext during upload and download. Revocation stops future access through the link. It cannot remove copies already downloaded by recipients. Physical erasure depends on the storage device.

<details>
<summary><strong>Storage paths and key management</strong></summary>

Start the backend from the same working directory each time so it resolves the same database and upload paths.

| Default location | Contents |
| --- | --- |
| `sentinelshare/data/` | H2 database with accounts, link records and audit history |
| `sentinelshare/uploads/` | Encrypted file contents |
| `~/.sentinelshare/master.key` | Generated master key outside the repository |

You can supply a Base64-encoded 32-byte key through `SENTINEL_MASTER_KEY`. Preserve the same key across restarts. Losing it can make existing uploads unreadable. Keep keys, database files and uploads out of version control.

</details>

## Testing

The verified backend run passed **42 tests across 12 test classes**, with zero failures, errors or skipped tests. The frontend production build and ESLint checks also passed.

| Backend coverage | Tests |
| --- | ---: |
| Encryption, integrity and secure wipe | 16 |
| API validation, authentication and ownership | 9 |
| Audit access and LogSentinel rules | 8 |
| Link lifecycle, cleanup and restart persistence | 8 |
| Spring application startup | 1 |
| **Total** | **42** |

Run the checks from the repository root after installing the frontend dependencies.

```powershell
npm.cmd --prefix frontend run lint
npm.cmd --prefix frontend run build
Push-Location sentinelshare
try {
    .\mvnw.cmd test
} finally {
    Pop-Location
}
```

## Source code

- [React components](frontend/src/components/) — sender, recipient and administrator views
- [API clients](frontend/src/api/) — frontend requests to Spring Boot
- [Java backend](sentinelshare/src/main/java/com/sentinelshare/) — controllers, authentication, file lifecycle, encryption and auditing
- [Backend tests](sentinelshare/src/test/java/com/sentinelshare/) — unit and integration tests

---

**Software Engineering · UET Lahore**

Khuld Fatima · Iman Irfan · Khadija
