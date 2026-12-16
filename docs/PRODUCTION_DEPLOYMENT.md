# UDAAN — Production Deployment & Operations Guide

> *"Every voice deserves a chance to be discovered."*

This guide covers everything required to deploy, configure, migrate, back up, and verify **UDAAN** in production.

---

## 1. Implemented vs. Owner-Supplied Prerequisites

| Area | Already Implemented in Code | Still Requires Your Accounts / Decisions |
| :--- | :--- | :--- |
| **Backend App & Security** | Spring Boot 4.1.2, JWT auth, BCrypt, role/ownership guards, JSON error responses, readiness endpoint | Hosting provider (VM, PaaS, container host) & your strong `UDAAN_JWT_SECRET` |
| **Database** | MySQL 8 entities, `application-prod.properties` (`ddl-auto=validate`), non-destructive additive schema | Managed MySQL 8 instance, credentials, and TLS connection string |
| **Media Storage** | `LocalMediaStorageService` + `S3MediaStorageService` (AWS SDK v2 `s3`, private ACLs, native `Range` `206` streaming) | Your AWS S3, Cloudflare R2, or MinIO bucket + access keys |
| **Media Migration** | Explicit standalone `MediaMigrationCli` (`--dry-run`, `--execute`, `--verify-only`, resumable, preserves local files & DB keys) | Running `--dry-run` and `--execute` against your bucket when ready |
| **Frontend & SPA Routing** | `VITE_API_BASE_URL` env config (zero hardcoded `localhost:8080` in `dist`), `nginx.conf` SPA fallback + security headers | Your domain name, DNS records, HTTPS certificate, and static/Nginx host |
| **Containers** | `backend/udaan-backend/Dockerfile`, `frontend/Dockerfile`, `docker-compose.yml`, `.env.example` templates | Production `.env` / secrets manager values |

---

## 2. Recommended Hosting Architecture

```text
[Browser Users]
      │ HTTPS (TLS)
      ▼
[Domain + Reverse Proxy / CDN]
  ├── https://udaan.yourdomain.com     ──► [Frontend Static / Nginx SPA Container]
  └── https://api.udaan.yourdomain.com ──► [Backend Spring Boot Container (port 8080)]
                                                 ├──► [Managed MySQL 8 (udaan_db)]
                                                 └──► [Private S3 / Cloudflare R2 Bucket]
```

*Alternative single-domain routing:* Serve frontend on `https://udaan.yourdomain.com` and proxy `/api/` on the same reverse proxy to the backend container; build frontend with `VITE_API_BASE_URL=/api`.

---

## 3. MySQL Production Setup & Schema Verification

1. Provision a managed **MySQL 8** instance with automated daily snapshots and TLS enabled.
2. Create the database and least-privilege user (`udaan_db` / `udaan_app`).
3. Ensure additive columns exist before launching `SPRING_PROFILES_ACTIVE=prod` (`ddl-auto=validate`):
   - `talents`: `city`, `headline`, `about`, `genres`, `languages`, `vocal_style`, `experience_level`, `experience_summary`, `availability`, `portfolio_public`, `profile_photo_storage_key`, `profile_photo_filename`, `profile_photo_content_type`, `profile_photo_size`, `portfolio_updated_at`.
   - `portfolio_media`: metadata table (`talent_id` FK -> `talents.id`).
   - `opportunity_applications`: nullable `talent_id` (`BIGINT NULL`).
4. Never use `ddl-auto=create` or `create-drop` in production.

---

## 4. S3-Compatible Bucket Configuration (AWS S3 / Cloudflare R2 / MinIO)

UDAAN streams media exclusively through the Spring Boot backend so private portfolios (`portfolioPublic = false`) remain protected by JWT/ownership checks (`403` to unauthorized users).

### Bucket Security Checklist
1. **Block all public access** on the bucket (`Block Public Access = ON` in AWS S3; do **not** attach a public custom domain or public read policy in Cloudflare R2).
2. Enable default server-side encryption (SSE-S3 / R2 default encryption).
3. Create an IAM API token / key pair scoped strictly to that single bucket with `GetObject`, `PutObject`, `DeleteObject`, and `ListBucket` (optional for HeadObject).

### Provider Settings
- **AWS S3:**
  - `UDAAN_STORAGE_PROVIDER=s3`
  - `UDAAN_S3_ENDPOINT=` *(leave blank)*
  - `UDAAN_S3_REGION=ap-south-1` *(your bucket region)*
  - `UDAAN_S3_PATH_STYLE_ACCESS=false` *(optional; AWS standard virtual-hosted or `true`)*
- **Cloudflare R2:**
  - `UDAAN_STORAGE_PROVIDER=s3`
  - `UDAAN_S3_ENDPOINT=https://<ACCOUNT_ID>.r2.cloudflarestorage.com`
  - `UDAAN_S3_REGION=auto`
  - `UDAAN_S3_PATH_STYLE_ACCESS=true`

> If `UDAAN_STORAGE_PROVIDER=s3` is set with missing bucket/credentials or invalid endpoint, Spring Boot **fails fast on startup** rather than silently falling back to local disk.

---

## 5. Complete Environment-Variable Reference

### Backend (`application-prod.properties` + `application.properties`)

| Variable | Required in Prod | Default in Dev | Description |
| :--- | :---: | :--- | :--- |
| `SPRING_PROFILES_ACTIVE` | Yes (`prod`) | *(none)* | Activates production profile (`ddl-auto=validate`, graceful shutdown) |
| `SPRING_DATASOURCE_URL` | Yes | `jdbc:mysql://localhost:3306/udaan_db` | Production MySQL JDBC URL (`?useSSL=true&requireSSL=true`) |
| `SPRING_DATASOURCE_USERNAME` | Yes | `udaan_app` | MySQL application user |
| `UDAAN_DB_PASSWORD` | Yes | *(none)* | MySQL password (never commit) |
| `UDAAN_JWT_SECRET` | Yes | *(none)* | Base64-encoded >=32-byte HMAC-SHA key (`openssl rand -base64 32`) |
| `UDAAN_JWT_EXPIRATION` | No | `86400000` | JWT validity in ms (24 hours) |
| `UDAAN_CORS_ALLOWED_ORIGINS` | Yes | `http://localhost:5173` | Comma-separated exact HTTPS frontend origin(s) |
| `PORT` | No | `8080` | HTTP server listen port |
| `UDAAN_STORAGE_PROVIDER` | Yes (`s3` or `local`) | `local` | Media backend (`local` or `s3`) |
| `UDAAN_UPLOAD_DIR` | If `local` | `uploads/portfolio` | Local directory outside webroot when `provider=local` |
| `UDAAN_S3_ENDPOINT` | For R2/MinIO | *(empty)* | S3-compatible endpoint URL |
| `UDAAN_S3_REGION` | If `s3` | `us-east-1` (`auto` in prod) | Cloud region (`auto` for R2) |
| `UDAAN_S3_BUCKET` | If `s3` | *(empty)* | Target private bucket name |
| `UDAAN_S3_ACCESS_KEY` | If `s3` | *(empty)* | Bucket API access key ID |
| `UDAAN_S3_SECRET_KEY` | If `s3` | *(empty)* | Bucket API secret access key |
| `UDAAN_S3_PATH_STYLE_ACCESS` | No | `true` | Use path-style S3 URLs (`true` recommended for R2/MinIO) |
| `UDAAN_S3_KEY_PREFIX` | No | *(empty)* | Optional S3 folder prefix (e.g. `prod`); DB `storage_key` stays unchanged |

### Frontend Build Variable

| Variable | Default in Dev | Default in Prod Build | Description |
| :--- | :--- | :--- | :--- |
| `VITE_API_BASE_URL` | `http://localhost:8080/api` | `/api` | Backend base URL baked into Vite bundle at `npm run build` time |

---

## 6. Domain, HTTPS, & Reverse Proxy Setup

1. Point DNS `A`/`CNAME` records for your frontend and API domain(s) to your load balancer/server.
2. Provision TLS certificates (e.g., Let's Encrypt / Cloudflare SSL).
3. On your reverse proxy (Nginx example for `api.udaan.yourdomain.com`):
   - Set `client_max_body_size 115M;` so 100 MB video uploads reach Spring Boot (`max-request-size=110MB`).
   - Forward `Authorization` and `Range` headers (`proxy_set_header Range $http_range;`).
   - Disable response buffering for streaming (`proxy_buffering off;` or standard range chunk passthrough).
4. Set `UDAAN_CORS_ALLOWED_ORIGINS=https://udaan.yourdomain.com` on the backend (never `*`).

---

## 7. Backend & Frontend Deployment Instructions

### Option A: Docker / Container Build
```bash
# Build images
docker build -t udaan-backend ./backend/udaan-backend
docker build --build-arg VITE_API_BASE_URL=https://api.udaan.yourdomain.com/api -t udaan-frontend ./frontend
```

### Option B: Direct Host Build
```bash
# Backend JAR
cd backend/udaan-backend
./mvnw clean package -DskipTests
SPRING_PROFILES_ACTIVE=prod java -jar target/udaan-backend-0.0.1-SNAPSHOT.jar

# Frontend static bundle
cd frontend
npm ci
VITE_API_BASE_URL=https://api.udaan.yourdomain.com/api npm run build
# Serve frontend/dist using frontend/nginx.conf
```

---

## 8. Media Migration Procedure (Local -> S3/R2 Without Data Loss)

Existing local files and MySQL `storage_key` rows remain **unchanged** until you explicitly run the standalone `MediaMigrationCli` tool (it never runs automatically on app startup and **never** deletes local source files):

1. Set your read-only DB credentials (`SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `UDAAN_DB_PASSWORD`), `UDAAN_UPLOAD_DIR`, and `UDAAN_S3_*` variables.
2. **Dry-run first (makes zero S3 writes):**
   ```bash
   cd backend/udaan-backend
   ./mvnw -q compile exec:java -Dexec.mainClass="com.udaan.udaan_backend.tools.MediaMigrationCli" -Dexec.args="--dry-run"
   ```
3. **Execute resumable copy & verification:**
   ```bash
   ./mvnw -q compile exec:java -Dexec.mainClass="com.udaan.udaan_backend.tools.MediaMigrationCli" -Dexec.args="--execute"
   ```
   - Skips objects already present in the target bucket (`HEAD` check) so interrupted runs resume cleanly.
   - Verifies each uploaded object exists in the bucket.
4. **Verify-only audit before switching backend `UDAAN_STORAGE_PROVIDER=s3`:**
   ```bash
   ./mvnw -q compile exec:java -Dexec.mainClass="com.udaan.udaan_backend.tools.MediaMigrationCli" -Dexec.args="--verify-only"
   ```
5. Switch `UDAAN_STORAGE_PROVIDER=s3` and restart the backend; retain local backups of `UDAAN_UPLOAD_DIR` until after post-deployment verification.

---

## 9. Database Backup, Restore, & Rollback

### Backup Before Every Release
```bash
mysqldump --single-transaction --routines --triggers -h "$DB_HOST" -u "$DB_USER" -p udaan_db > "backup_udaan_$(date +%F_%H%M).sql"
```
Also back up `UDAAN_UPLOAD_DIR` (if `local`) or enable bucket versioning (if `s3`).

### Rollback Procedure
- **Application Rollback:** Redeploy the previous backend JAR/image tag and previous frontend `dist/` asset bundle; keep `udaan_db` intact.
- **Storage Rollback:** Because local source files and DB `storage_key` values are never overwritten during migration, switching `UDAAN_STORAGE_PROVIDER` back to `local` immediately serves preserved local files.
- **Database Restore:** Restore snapshot into a temporary database first, inspect row counts (`users`, `talents`, `portfolio_media`, `opportunities`, `opportunity_applications`), and promote only after verification.

---

## 10. Post-Deployment Smoke Tests

Run these checks immediately after deploying:
1. **Health & Readiness:**
   - `GET https://api.udaan.yourdomain.com/api/health` -> `200`
   - `GET https://api.udaan.yourdomain.com/api/health/db` -> `200` `{"status":"Connected"}` (must **not** contain `"database"`)
   - `GET https://api.udaan.yourdomain.com/api/health/ready` -> `200` `{"status":"READY","database":"Connected","storageProvider":"s3"}`
2. **CORS Check:** Preflight `OPTIONS` from `https://udaan.yourdomain.com` returns `200`; preflight from another origin returns `403`.
3. **Auth & SPA Routing:** Open `https://udaan.yourdomain.com/auth/singer`, `/auth/organizer`, and `/singers/<public_id>` directly in a fresh tab (hard refresh F5 must return `200`, never Nginx `404`).
4. **Media & Range Streaming:** Upload a test photo + audio/video clip on a test singer account, seek inside audio/video (confirm HTTP `206` with `X-Content-Type-Options: nosniff`), toggle visibility to **Private** (confirm incognito returns `403`), then switch back or remove the test item.
