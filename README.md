# Jianwei · Digital Museum of Intangible Cultural Heritage

A small site for introducing Chinese intangible cultural heritage: browse the archive, book a workshop, read what other visitors wrote, and ask the guide in the corner about anything you don't recognise.

Vue 3 on the front, Spring Boot and MySQL behind it. It started as a course project and kept growing — the archive and its detail pages were the original scope, everything else (activities, rankings, quiz, wish wall, check-in points, in-site messages, the AI guide) was added later, one piece at a time.

The interface is in Chinese; this README is in English.

## Running it

You'll need JDK 17, Maven, Node 18+, and MySQL. Tested on MySQL 5.7 and 8.0.

**1. Database**

Nothing to import by hand. On startup the backend runs `backend/src/main/resources/db/schema.sql` and `data.sql`. Both are written to be idempotent, so the first start creates the `jianwei_ich` database, the tables and the demo data, and later restarts won't duplicate anything.

Credentials come from environment variables and fall back to `root` with an empty password. If your MySQL has a password, set it before starting:

```powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "your-password"
```

**2. Backend**

```powershell
cd backend
mvn spring-boot:run
```

Port 8080 by default. On my machine that port is taken by a system service, so I run it on 18080:

```powershell
$env:SERVER_PORT = "18080"
mvn spring-boot:run
```

**3. Frontend**

```powershell
cd frontend
npm install
npm run dev
```

The dev server proxies `/api` to `http://localhost:8080`. If the backend is on a different port:

```powershell
$env:VITE_API_TARGET = "http://127.0.0.1:18080"
npm run dev
```

`npm run build` produces `dist`.

## Demo accounts

| Role | Email | Password |
| --- | --- | --- |
| Visitor | visitor@feiyi.local | Visitor@123456 |
| Admin | admin@feiyi.local | Admin@123456 |

The admin account unlocks the panel where entries and activities are created and edited.

## Layout

```
frontend/    Vue 3 + Vite + Element Plus
  src/views       home, archive, detail, activities, rankings, quiz, profile, admin
  src/components  header, footer, notice bar, archive card, AI guide drawer
  src/services    http.js is the axios instance, api.js groups the endpoints
  src/stores      login state, a plain reactive object — no Pinia
  src/styles      the paper-and-cinnabar styling
backend/     Spring Boot 3.2 + MyBatis
  src/main/java/com/jianwei/feiyi
    controller  18 controllers, split by business area
    service / mapper / entity / dto
  src/main/resources
    db/         schema and seed data
    mapper/     MyBatis XML
docs/        screenshots used below
```

## A few decisions worth explaining

Login uses a session cookie rather than a token. Axios is set up with `withCredentials` and the backend allows the frontend origin through CORS, so the cookie travels on its own and there's no refresh-token dance to write.

Avatars and activity covers are uploaded as `multipart`, land in `backend/uploads`, and are capped at 5MB per file.

The AI guide doesn't require an external model. With no `OPENAI_API_KEY` set it searches the archive text in the database and stitches an answer out of the closest entries; with a key set it calls an OpenAI-compatible endpoint, and `OPENAI_BASE_URL` can point somewhere else.

All the archive text in `data.sql` — history, techniques, the questions at the end of each entry — I wrote myself. It reads well, but I didn't check every claim against a source.

## Screenshots

Home. The notice bar and the counters under the hero are both live data.

![Home page](docs/screenshots/home.jpg)

The seasonal activities. Each card carries its own seating counter.

![Activities](docs/screenshots/activities.jpg)

Rankings, split into most-read and most-favourited.

![Rankings](docs/screenshots/ranking.jpg)

A detail page — long-form text with a table of contents, and a notes section at the bottom for visitors.

![Detail page](docs/screenshots/detail.jpg)

Profile: favourites, notes, bookings and browsing history in one place.

![Profile](docs/screenshots/profile.jpg)

## Known gaps

- Booking an activity has no locking. Two people grabbing the last seat at the same moment can both succeed.
- Uploaded images are neither compressed nor cleaned up, so `uploads` grows over time and nothing prunes it.
- The API reference and the table description under `docs/` were written back when the project had 23 endpoints and 6 tables. It now has 83 and 27. I haven't got round to rewriting them.
- No tests beyond two integration tests against an H2 database; the frontend has none.
