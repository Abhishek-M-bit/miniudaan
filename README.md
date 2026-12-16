# UDAAN — Singing Talent Discovery & Opportunity Platform

> *"Every voice deserves a chance to be discovered."*

**UDAAN** is a dual-portal web application built exclusively for singing talent discovery, singer portfolios, and singing opportunities (auditions, playback calls, competitions, fellowships, and live concerts).

---

## Technology Stack

- **Frontend (`frontend/`):** React 19, Vite, React Router DOM, Axios
- **Backend (`backend/udaan-backend/`):** Java 21, Spring Boot 4.1.2, Spring Security (JWT + BCrypt), Spring Data JPA / Hibernate
- **Database:** MySQL 8 (`udaan_db`)
- **Media Storage:** Local disk storage (`uploads/portfolio`) for singer profile photos, audio recordings, and video performances

---

## Key Features

### Singer Portal
- Singer registration and JWT login
- Singing profile creation and editing
- Professional Singer Portfolio Manager (profile photo, genres, languages, experience, availability, audio/video uploads, YouTube/Vimeo links, featured media, ordering, and public/private visibility)
- Public read-only Singer Portfolio page (`/singers/:id`)
- Discover Singers directory with genre, language, location, experience, and availability filters
- Browse/search singing opportunities, save/unsave opportunities, submit applications, and withdraw applications
- Account settings and password update

### Organizer (Opportunity Provider) Portal
- Organizer registration and JWT login
- Organization profile creation and editing
- Create, edit, and delete singing opportunities
- Discover public singer portfolios
- Review received applications, inspect attached singer portfolios, and update application statuses
- Account settings and password update

---

## Prerequisites

- **Java 21** (JDK 21)
- **Node.js 18+** and **npm**
- **MySQL 8** running locally on port `3306`

---

## Local Setup & Run Instructions

### 1. Create the MySQL Database (First Time Only)

Run these commands in MySQL:

```sql
CREATE DATABASE IF NOT EXISTS udaan_db;
CREATE USER IF NOT EXISTS 'udaan_app'@'localhost' IDENTIFIED BY 'YOUR_STRONG_PASSWORD';
GRANT ALL PRIVILEGES ON udaan_db.* TO 'udaan_app'@'localhost';
FLUSH PRIVILEGES;
```

*(Spring Boot uses `spring.jpa.hibernate.ddl-auto=update`, so tables are created automatically on first startup without wiping existing data.)*

### 2. Start the Backend (`http://localhost:8080`)

In PowerShell:

```powershell
cd backend\udaan-backend
$env:UDAAN_DB_PASSWORD = "YOUR_STRONG_PASSWORD"
$env:UDAAN_JWT_SECRET = [Convert]::ToBase64String((1..32 | ForEach-Object { Get-Random -Maximum 256 }))
.\mvnw.cmd spring-boot:run
```

> **Tip:** To keep existing user logins valid across backend restarts, reuse the same `UDAAN_JWT_SECRET` value in your terminal session.

Uploaded singer media files are stored locally under `backend/udaan-backend/uploads/portfolio` outside the frontend public folder.

### 3. Start the Frontend (`http://localhost:5173`)

Open a second terminal:

```powershell
cd frontend
npm install
npm run dev
```

Open **http://localhost:5173** in your browser.

---

## Verification Commands (Safe for Local Data)

Backend automated tests use an isolated H2 in-memory test profile (`@ActiveProfiles("test")`) and will not modify your local `udaan_db` database or uploaded media.

- **Run backend automated tests:**
  ```powershell
  cd backend\udaan-backend
  .\mvnw.cmd test
  ```

- **Run frontend lint and production build:**
  ```powershell
  cd frontend
  npm run lint
  npm run build
  ```

---

## Quick Demonstration Walkthrough

1. Open **http://localhost:5173** and choose **I'm a Singer** or **I'm an Opportunity Provider** to register or sign in.
2. As an **Organizer**, complete your Organization Profile, post a singing opportunity, and browse **Discover Singers**.
3. As a **Singer**, complete your **My Portfolio** (add genres, languages, bio, photo, and audio/video samples), browse opportunities, save or apply to an audition, and preview your public portfolio at `/singers/:id`.
4. Return to the **Organizer** portal under **Applications Received** to view the singer's application and update its status.
