# Aisomedo

**From instant captured media to Instagram Reels. You stay in control.**

Aisomedo aims to simplyfy the way organizations create and publish branded Instagram Reels by providing them with a dedicated workspace tailored for their needs. Our platform allows users to effortlessly collect media, select the order and sections of their videos, and review the final product before giving their approval for publication. This streamlined process ensures that the branding remains consistent and that organizations maintain their unique style throughout their content.

With the growing prominence of video content on social media platforms, particularly Instagram, businesses are seeking innovative ways to engage their audience. Aisomedo addresses this demand by offering a centralized solution where media collection, editing, branding, captions, and review processes coexist harmoniously, offering a flow that eliminates the chaotic nature of content creation.

![Aisomedo dashboard with an active package and a review ready to open](web/public/promotion/web/dashboard.png)

## Why Aisomedo?

- **One place to prepare a post.** Media, editing, branding, captions, and review belong to the same publishing flow.
- **Keep your style.** Add your logo and optional opening and closing cards to a vertical Reel.
- **Keep the final decision.** Approve, skip, or reschedule a review. Opening a preview does not publish it.
- **Keep a clear history.** A package is completed only after Instagram confirms publication. You can view past packages and activity.
- **Use web and Android.** Pair trusted browsers and phones with organization-specific one-time codes. There are no passwords or user roles; clients within the same organization have equal access.

This is a self-hosted project under active development, not a managed social media service. No measured productivity claims are made.

## Start locally on Windows

Install **Git, PowerShell, and Docker Desktop**; start Docker's Linux container engine. The stack uses **Node.js 26.13.0/npm, React 19.3.1, TypeScript, Vite; Python 3.12/uv, FastAPI/Uvicorn; PostgreSQL 18, SQLAlchemy, psycopg, Alembic; FFmpeg/ffprobe, Pillow/pillow-heif; Caddy 2; Cryptography/Fernet, HTTPX, and the Meta Instagram API**. Docker installs these runtime/build dependencies; host Node is only needed for web development. Android (Kotlin/Jetpack Compose) and Firebase/FCM are optional.

1. Run in PowerShell (skip the first two lines if already in the repository):

   ```powershell
   git clone https://github.com/35HaRRy/aisomedo.git
   Set-Location aisomedo
   powershell -NoProfile -ExecutionPolicy Bypass -File .\ops\start-local.ps1 -OrganizationName "Organization Name" -PairingCode
   ```

2. On first startup, the script creates private **`ops/.env.local`** with the required initial values below. No manual credentials are needed for the local demo. If the file already exists, check these assignments; the script preserves existing values and only adds a missing encryption key.

   | Required setting | Initial local value |
   | --- | --- |
   | `POSTGRES_PASSWORD` | Automatically generated database password |
   | `SIGNED_URL_SECRET` | Automatically generated signing secret |
   | `META_TOKEN_ENCRYPTION_KEY` | Automatically generated Fernet key; shared by API/worker |
   | `PUBLIC_BASE_URL`, `PUBLIC_HTTPS_ORIGIN` | Both `http://localhost:9081` |
   | `COOKIE_SECURE` | `false` for local HTTP only |

   Keep secrets stable and private; never commit this file or put secrets in `VITE_*`. Compose supplies `DATABASE_URL`; do not add a host database URL.

3. Open **http://localhost:9081**, choose **Uygulamayı aç**, then enter the printed one-time code and a browser name to **Eşleştir**.
4. For rendering/scheduling, opt in separately and type `START` when prompted:

   ```powershell
   powershell -NoProfile -ExecutionPolicy Bypass -File .\ops\start-local.ps1 -StartWorker
   ```

   Keep the test plan disabled: a configured worker can publish after approval. Real Instagram publishing requires a professional account, an Instagram Login token with publishing permissions, and publicly reachable HTTPS media URLs; localhost is not sufficient. Browser OAuth currently uses a stub; use **Instagram erişim tokenı → Token ile bağlan** instead.

[Detailed Windows setup, environment/Meta settings, and native installation →](docs/guide/windows-local-setup.md) · [Browser setup, restart/stop, and Android connection →](docs/guide/getting-started.md)

## Organizations

Organization **name and email are required**; phone is optional. Names are unique after whitespace/Unicode/case normalization. Existing installation data and paired clients are attached to **Kaizen Aikido Akademi**, email **kaizenaikidoakademi@gmail.com**, with no phone number. Existing credentials and media paths are preserved; new organizations complete their own setup.

Run these commands in the configured backend environment (`DATABASE_URL` must point to the intended database):

```powershell
uv run --project backend dojo-organizations create --name "Organization Name" --email "dojo@example.com"
uv run --project backend dojo-organizations list
uv run --project backend dojo-create-pairing-code create-code --organization "Organization Name"
uv run --project backend dojo-organizations deactivate --name "Organization Name"
```

For the local Docker installation, use the same arguments after `docker compose --env-file ops/.env.local -p aisomedo-local -f ops/docker-compose.prod.yml -f ops/docker-compose.local.yml exec backend .venv/bin/dojo-organizations` (or `.venv/bin/dojo-create-pairing-code`). To get a pairing code for another existing organization, replace the `-OrganizationName` value in the startup command (for example `-OrganizationName "Organization Name" -PairingCode`); if omitted, it defaults to Kaizen Aikido Akademi.

**Deactivation stops access and work, not just new logins.** Existing browser/device credentials, unused pairing codes, live connections, rendering, scheduling, and new publication requests are blocked. Data is retained. An Instagram request already sent cannot be recalled; an uncertain result must not be blindly retried. Reactivation and organization deletion are not provided.

`dojo-settings` and `dojo-render` also require `--organization`. The consent-policy text/version remains installation-wide; each organization accepts it separately. Archived guides describe historical single-workspace commands; add the organization argument when using those examples.

The API and worker must share the same media volume, including `.signed-url-revocations` (cross-process signed-link cancellation). Keep this directory in media backups. Its tiny markers can be pruned only after the maximum signed-link lifetime has elapsed.

### Upgrading an existing installation

Stop **both the API and worker**, then take a consistent database/media backup using the existing backup procedure. Update the application images/code, run the serialized schema initializer (`python -m dojo.schema` in the configured backend runtime), then restart the new API and, when intended, the worker. Do not run old and new processes against the upgraded schema together. The migration creates Kaizen and backfills ownership without resetting data. Downgrade is intentionally refused; restore the pre-upgrade backup to roll back. Do not delete volumes to upgrade.

## Run the web frontend

Install **Node.js 26.13.0** and keep the backend running at **http://localhost:8000** ([backend setup →](docs/guide/windows-local-setup.md)). In a new PowerShell terminal, from the repository root:

```powershell
Set-Location web
npm ci
npm run dev
```

Open **http://localhost:3000** and pair with a fresh one-time code. The frontend forwards API requests to the backend on port 8000. Stop the frontend with **Ctrl+C**.

## Reusable local commands

Run these from the repository root in PowerShell. None of them deletes data or volumes.

```powershell
# Define the compose command once per terminal session
$dc = @('compose', '--env-file', '.\ops\.env.local', '-p', 'aisomedo-local', '-f', '.\ops\docker-compose.prod.yml', '-f', '.\ops\docker-compose.local.yml')

# Get a pairing code without restarting anything (backend must be running)
docker @dc exec backend .venv/bin/dojo-create-pairing-code create-code --organization "Organization Name"

# Rebuild and re-run one component after code changes: db, backend, gateway, or worker
docker @dc up -d --build --wait backend

# Restart a component without rebuilding
docker @dc restart backend

# Status, logs, and stop (containers and data are kept)
docker @dc ps
docker @dc logs -f --tail 100 backend
docker @dc stop
```

The worker can publish after approval: start it only with `start-local.ps1 -StartWorker` (or `docker @dc up -d --build --wait worker`) when you intend to. During a schema upgrade, stop the worker before rebuilding the backend (see [Upgrading](#upgrading-an-existing-installation)).

## A simple publishing flow

Each organization has separate packages, media, settings, Instagram credentials, and publication work. A pairing code determines the organization; there is no organization picker or shared client list.

### 1. Upload and arrange your media

Open **Güncel Paket**. Expand **Fotoğraf ve video yükle** and select files. Wait until each file is accepted into the package. Then arrange the media and choose the video sections you want to keep.

![The active package, media cards, and saved Reel preview](web/public/promotion/web/package.png)

Save your edits before rendering. An empty video selection means “use the whole video,” not “remove the video.” [Detailed upload and editing guide →](docs/guide/publishing-a-reel.md#1-upload-media)

### 2. Prepare and review the Reel

Render the saved montage, then open the publication review from **Kontrol Paneli** when it is ready. Check both the Reel and its caption. Rendering a preview does not publish it.

![Publication review with the Reel, caption, and three decision options](web/public/promotion/web/review.png)

[Rendering, manual review, and schedule details →](docs/guide/publishing-a-reel.md#3-render-and-open-a-review)

### 3. Approve, or choose another time

Choose **Onayla ve yayınla** only when you want to publish, then confirm. Or use **Bu zamanı atla** / **Başka zamana planla**. A failed or uncertain send is not a completed publication; refresh and check the result before trying again.

After Instagram confirms success, find the package under **Tamamlanmış paketler**. [Decisions and completion →](docs/guide/publishing-a-reel.md#4-make-a-decision) · [Settings and recovery →](docs/guide/settings-and-recovery.md)

New-browser walkthroughs explain the important controls. Use **Tüm tanıtımları geç** to skip them all, or **Yardım → Tanıtımları yeniden başlat** to see them again. Tour preferences stay in that browser.

## Built with

| Part | Technology |
| --- | --- |
| Web workspace | React 19.3.1, TypeScript, Vite, Node.js 26.13.0 |
| Android client | Kotlin, Jetpack Compose |
| API | FastAPI |
| Domain and data | Python, SQLAlchemy, Alembic, PostgreSQL |
| Background work | Dedicated scheduler, FFmpeg rendering, Instagram publishing |
| Operations | Docker Compose, Caddy, GitHub Actions, signed Android releases |

Repository: `web/`, `android/`, `backend/`, `dojo-core/`, `worker/`, and `ops/`. See [domain terms](CONTEXT.md), [product design](docs/specs/dojo-reel-publishing-mvp.md).

For independent shared HTTPS ingress, use the [package-only deployment guide](ops/gateway/README.md). CI bundles Aisomedo's site/adapter; no server checkout/build is needed. The shared gateway is managed separately.

For web development, install Node.js 26.13.0, then run `npm ci` and `npm run dev` inside `web/`. For checks, use `npm run typecheck`, `npm test`, `npm run build`, and `npm run test:browser`. The Python workspace uses Python 3.12 and `uv`; backend/domain/worker integration tests also need PostgreSQL through Docker and FFmpeg.

## Android app

Use the native Android client to upload media, follow your package, and open reviews from your phone.

- [Download signed APK · v0.2.0](https://github.com/35HaRRy/aisomedo/releases/download/android-v0.2.0/aisomedo.apk)
- [Download SHA-256 checksum](https://github.com/35HaRRy/aisomedo/releases/download/android-v0.2.0/aisomedo.apk.sha256)
- [All Android releases](https://github.com/35HaRRy/aisomedo/releases)

Download the APK to your phone, allow installation from that source when Android asks, and install it. Enter your installation’s **HTTPS server address**, then pair with a fresh one-time code. `localhost` on a phone is the phone itself, not your Windows computer. The local loopback-only demo above is not a phone-accessible HTTPS deployment.

[Android installation and connection steps →](docs/guide/getting-started.md#android-installation-and-connection)
