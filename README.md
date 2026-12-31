# SentinelShare

Share an encrypted file through a link that expires after a chosen time or number of downloads. The sender can revoke access early. Recipients can download without creating an account.

Built for the Software Engineering course at UET Lahore by Khuld Fatima, Iman Irfan and Khadija.

## How it works

1. **Send a file.** Sign in, choose a file up to 10 MB, set an expiry and download limit, and optionally add a file password.
2. **Share the link.** Send the generated URL to the recipient. For password-protected files, communicate the password separately.
3. **Receive a file.** Open the link or paste it into **Receive a file**. Enter the file password if prompted.
4. **Manage access.** Open **My links** to check remaining downloads or revoke a link. Expired and exhausted links stop granting access. The backend retries failed cleanup.
5. **Review activity.** Administrators can filter audit events, inspect LogSentinel alerts and export reports as CSV or TXT.

LogSentinel flags patterns such as repeated failed access and a successful download following earlier failures. An alert gives an administrator a reason to review the event history.

## Run locally

Use PowerShell with Git, JDK 17 and Node.js 22.12+ with npm. The repository includes the Maven wrapper.

### Terminal 1 — Spring Boot API

```powershell
git clone https://github.com/KhuldFatima/SentinelShare.git
cd SentinelShare
cd sentinelshare
.\mvnw.cmd spring-boot:run
```

### Terminal 2 — React and TypeScript frontend

Open another terminal at the repository root (the folder containing both frontend and sentinelshare).

```powershell
npm.cmd --prefix frontend ci
npm.cmd --prefix frontend run dev
```

Open [localhost:5173](http://localhost:5173). Vite forwards requests under `/api` to Spring Boot on port 8080. Both processes must stay running. Links containing localhost work only on the machine running the application.

### Optional administrator setup

To create the initial `admin` account, run the following from the backend directory before starting Spring Boot. Stop the existing backend first if it is already running.

```powershell
$secret = Read-Host "Choose a unique admin password" -AsSecureString
$env:SENTINEL_ADMIN_PASSWORD = [System.Net.NetworkCredential]::new("", $secret).Password
try {
    .\mvnw.cmd spring-boot:run
} finally {
    Remove-Item Env:SENTINEL_ADMIN_PASSWORD
}
```

Sign in as `admin` and select **Audit & Alerts**. The startup setting creates an account only when needed. Changing it does not reset an existing password.

## Storage and security boundaries

The server encrypts file contents with AES-GCM and protects each file key with a master key. It checks SHA-256 integrity during download. Account passwords use salted PBKDF2-HMAC-SHA256.

| Local resource | Purpose |
| --- | --- |
| `sentinelshare/data/` | File-backed H2 database for accounts, link records and audit history |
| `sentinelshare/uploads/` | Encrypted file contents |
| `~/.sentinelshare/master.key` | Default master key generated outside the repository |

Start the backend from the same directory each time. An optional `SENTINEL_MASTER_KEY` supplies a Base64-encoded 32-byte key instead of the generated key. Preserve the same key across restarts. Losing it can make existing uploads unreadable. Keep keys, database files and uploads out of Git.

This is a local academic application. The server handles plaintext during upload and download. Revocation and cleanup affect the server copy only. They cannot erase copies already downloaded by recipients or guarantee physical erasure on every storage device.

## Verification

From the repository root, run the frontend checks and backend suite.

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

The integration run for [PR #7](https://github.com/KhuldFatima/SentinelShare/pull/7) passed 42 backend tests with zero failures, errors or skips. Coverage includes authentication, ownership, link expiry, cleanup retries, restart persistence, encryption, integrity checks and audit access.

## Explore the code

- [React components](frontend/src/components/) — workspace, recipient view and admin panel
- [Frontend API clients](frontend/src/api/) — requests to Spring Boot
- [Java backend](sentinelshare/src/main/java/com/sentinelshare/) — controllers, authentication, file lifecycle, security and auditing
- [Backend tests](sentinelshare/src/test/java/com/sentinelshare/) — unit and integration tests
