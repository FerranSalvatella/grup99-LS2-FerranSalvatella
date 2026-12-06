# Architecture

How ProTube is built: screens, data model, REST API, code organisation and the decisions behind them.
Requirements come from [REQUIREMENT.md](../REQUIREMENT.md). Any change to this document goes through a Pull Request.

## 1. Screens

| Screen                                       | Route               | Who                                 | Story         |
|----------------------------------------------|---------------------|-------------------------------------|---------------|
| Home: grid of videos, paginated              | `/`                 | everyone                            | US-04         |
| Video: player, info and comments             | `/videos/:id`       | everyone (comment: logged-in users) | US-05, 09, 10 |
| Search results                               | `/search?q=...`     | everyone                            | US-08         |
| Register / Login                             | `/register`, `/login` | visitors                          | US-01, US-02  |
| Profile (mine: editable, others: read only)  | `/users/:username`  | everyone                            | US-03         |
| Upload a video                               | `/upload`           | logged-in users                     | US-06         |
| Edit a video                                 | `/videos/:id/edit`  | only the owner                      | US-07         |
| Analytics                                    | `/analytics`        | logged-in users                     | US-11         |

Every screen has the same top bar: logo, search box, and "Log in" or "Upload" / "Profile" depending on the session.

## 2. Data model (PostgreSQL + JPA)

```
User ──< Video ──< Comment ──< Comment (replies, through parent)
  │                   │
  └────< CommentLike >┘
```

| Entity          | Main fields                                                                                       |
|-----------------|---------------------------------------------------------------------------------------------------|
| **User**        | id, username, email, passwordHash, description, avatarUrl, createdAt                              |
| **Video**       | id, title, description, category, tags (list of text), videoFileName, thumbnailFileName, width, height, duration, viewCount, createdAt, owner → User |
| **Comment**     | id, text, createdAt, author → User, video → Video, parent → Comment (empty if it is not a reply)  |
| **CommentLike** | id, user → User, comment → Comment (one like per user and comment)                                |

### Videos from the videoGrabber

On startup, if the database has no videos, the backend reads every `{id}.json` file in the store folder
(`ENV_PROTUBE_STORE_DIR`) and saves it as a `Video`: title, description, tags, category, view count, size and duration.
The `.mp4` and `.webp` files stay in the store folder and are served under `/media/**`.

## 3. REST API

| Method        | Path                                   | Purpose                                     |
|---------------|----------------------------------------|---------------------------------------------|
| GET           | `/api/videos?page=0&size=12`           | Paginated list                              |
| GET           | `/api/videos/{id}`                     | Detail (adds one view)                      |
| GET           | `/api/videos?search=...`               | Search in title, description and tags       |
| POST          | `/api/videos`                          | Upload (multipart: file + data)             |
| PUT           | `/api/videos/{id}`                     | Edit metadata (only the owner)              |
| GET / POST    | `/api/videos/{id}/comments`            | List / add comments                         |
| POST          | `/api/comments/{id}/replies`           | Reply to a comment                          |
| POST / DELETE | `/api/comments/{id}/like`              | Like / remove like                          |
| POST          | `/api/auth/register`, `/login`, `/logout` | Session                                  |
| GET           | `/api/auth/me`                         | Who is logged in                            |
| GET / PUT     | `/api/users/{username}`                | See / edit a profile                        |
| GET           | `/api/users/me/analytics`              | Stats of my videos                          |

Media files: `/media/{fileName}` (already configured in `MvcConfig`).

## 4. Code organisation

### Backend (`backend/`)

`controller` → `services` → `repository` → `entity`, plus a `dto` package for the classes that go in and out of the API.

* Controllers only handle HTTP and return DTOs, never entities.
* Services hold the business rules.
* Repositories are Spring Data JPA interfaces.
* Login: Spring Security, session with a cookie, passwords hashed with BCrypt.

### Frontend (`frontend/src/`)

| Folder        | Content                                                                  |
|---------------|--------------------------------------------------------------------------|
| `pages/`      | One component per screen (`HomePage`, `VideoPage`, ...)                  |
| `components/` | Reusable pieces: `NavBar`, `VideoCard`, `VideoGrid`, `VideoPlayer`, `CommentList`, `CommentForm` |
| `store/`      | Redux Toolkit store and slices (logged-in user, ...)                     |
| `api/`        | Calls to the backend                                                     |

Navigation with `react-router-dom`.

## 5. Decisions

| Topic                               | Decision                                                        | Why                                                    |
|-------------------------------------|-----------------------------------------------------------------|--------------------------------------------------------|
| Login type                          | Email + password, Spring Security session                       | It is what US-01/US-02 ask; simplest to explain        |
| HTTP client                         | `axios`                                                         | Already in the project and used by `useAllVideos.ts`   |
| Lombok                              | Not used                                                        | Explicit getters and setters are easier to read        |
| E2E tool                            | Playwright                                                      | The one taught in the course slides                    |
| Owner of the videoGrabber videos    | One `User` per channel, without password (cannot log in)        | Every video has an owner; one simple model             |
| Comments inside the videoGrabber JSON | Imported, with their author as a user without password        | Video pages are not empty in the demo                  |
| Thumbnail on upload                 | Optional; if missing, a default image is shown                  | Generating it with ffmpeg on the server adds complexity|
| Branches                            | Git flow: task branches and PRs to `develop`, releases to `main`| Course Git flow slides                                 |
| Database in development             | PostgreSQL from `compose.yaml` (`docker compose up db`)         | Same database as production (NFR-01)                   |
| Register: username                  | Made from the email (part before the `@`); if it is taken, a number is added (`anna2`, `anna3`...) | The form only asks for email and password (PG-26) |
| Password policy                     | At least 8 characters, with at least one letter and one number  | US-01 asks for a minimum policy (PG-26)                |
| Validation of the register data     | By hand in `UserService` (no extra library)                     | No new dependency; every rule is visible in the code (PG-26) |
| CSRF                                | Disabled in `SecurityConfig`                                    | React SPA with a session cookie; simplest setup. Known security trade-off, accepted for this project (PG-26) |
| Login and logout                    | Own `AuthController`: `POST /api/auth/login` with JSON (email, password) answers 200 + the user or 401; `POST /api/auth/logout` closes the session; `GET /api/auth/me` (needs login) says who is logged in | Same JSON style as register; every step of the login is visible in the code (PG-27) |
| After register                      | The frontend logs in with the same email and password and goes to the home page | US-01: "redirected to a logged-in state" (PG-28) |
| Session cookie from the frontend    | axios calls with `withCredentials: true`; CORS of `/api/**` allows credentials | The frontend (port 5173) and the API (port 8080) are different origins (PG-28) |
| Private pages in the frontend       | A `RequireAuth` component wraps the route of each private page; without session it sends to `/login` and, after the login, back to the wanted page | One reusable rule; upload and analytics use it when they are built (PG-29) |
| Session after reloading the page    | When the app starts it asks `GET /api/auth/me`; private pages wait for that answer | The Redux store is empty after F5 but the session cookie is still valid (PG-29) |
| Avatar                              | A link to an image (`avatarUrl` text), no file upload            | Simple JSON update, no file storage (PG-30)            |
| Public profile                      | Username, description and avatar; never the email               | The email is private (PG-30)                           |
| Change a profile                    | Only its owner: 401 without login, 403 for another user, 400 if the description (> 1000) or the avatar URL (> 255) is too long | Same limits as the database columns (PG-30) |
| Owner of an uploaded video          | The username of the uploader is saved in `authorName` (no owner relation for now); "only the owner" checks compare it with the logged username | No change to the data model or to the videoGrabber loader (PG-33) |
| Upload a video                      | `POST /api/videos` (multipart: file, title, description), login needed; only MP4, max 100 MB; title and description required; saved in the store folder with a new unique name | Every browser plays MP4; same rules as the database columns (PG-33) |
| Uploaded video without thumbnail    | The API gives `thumbnailUrl: null` and the frontend shows a default image; duration, width and height are 0 (not read from the file) | Reading them needs ffmpeg on the server (PG-33) |
| Search                              | `GET /api/videos?search=...`: the whole text (as it is, any upper or lower case) inside the title, the description or a tag; results in order of id, with the same pages as the list; empty search = all videos | The professor's MVP asks for tags too; one simple query (PG-35) |
| Search page                         | Search bar in the menu; Enter goes to `/search?q=...`, which shows up to 100 results in the video grid (no pages); empty search goes to the home page | First page of the backend with its maximum size; enough for the demo (PG-36) |
| Comments                            | `GET /api/videos/{id}/comments` is public (newest first); `POST` needs login; text required, max 1000 characters; the API gives the author's username, never the email; replies (`parent`) come in PG-43 | US-09; same style as the other limits (PG-37) |
| E2E tests                           | Playwright in `frontend/e2e/`, against the whole app (PostgreSQL + backend with the 2 sample videos of the tests + frontend); own CI job `e2e` | A true end-to-end test (NFR-02: "against a fresh environment") (PG-39) |
| Edit a video                        | `PUT /api/videos/{id}` (title, description, category, tags) only for the owner (`authorName` = logged username): 401 without login, 403 for another user, 400 with the same limits as the upload (category and each tag max 255); the edit page `/videos/:id/edit` shows the tags as text separated by commas | Same owner rule as PG-33; the API also gives the category (PG-42) |
| Replies to comments                 | `POST /api/comments/{id}/replies` (login needed, same text rules as a comment); one level only: a reply to a reply goes under the first comment; `GET` comments gives the comments that are not replies (newest first), each with its `replies` (oldest first) | The ticket shows the reply "under the first comment"; simple to show and to explain (PG-43) |
| Likes on comments                   | `POST /api/comments/{id}/like` likes, `DELETE` removes the like (both need login and answer the new `likeCount` and `likedByMe`); a second like of the same user does nothing (and the database does not allow it); `GET` comments gives `likeCount` and `likedByMe` (false for visitors) of every comment and reply | US-10 and the `CommentLike` model of this document (PG-44) |
| Stats of my videos                  | Every `GET /api/videos/{id}` adds one view to the video; `GET /api/users/me/analytics` (login needed) gives, for each video whose author is the logged user (newest first), `videoId`, `title`, `views`, `comments` (replies included) and `likes` (the likes of all its comments and replies, because videos have no likes of their own); no videos gives an empty list | US-11, the owner rule of PG-33 and the likes of PG-44 (PG-45) |
| Analytics page                      | Private page `/analytics` (link "Analytics" in the menu for logged users) that loads `GET /api/users/me/analytics` with the session; totals of views, comments and likes above a table with one row per video (the title is a link to the video); no videos shows "You have no videos yet" and a link to `/upload` | US-11 and the stats endpoint of PG-45 (PG-46) |
| Delivery with Docker                | `docker compose up --build` starts PostgreSQL (with a health check, data in the `postgres_data` volume) and the app: a multi-stage `Dockerfile` builds the jar with the `prod` Maven profile (frontend included) and runs it with Java 21; the app loads the videos of `./store` the first time and saves the uploaded ones there; `./store` is not in Git: it is filled with `docker compose run --rm videograbber` before `docker compose up`; `scripts/check-docker-compose.sh` checks it in the CI with a small sample store | NFR-03 (PG-47) |
| E2E tests of the main flows        | Playwright tests in `frontend/e2e/` for the home page, register and login, playing a video, uploading a video, searching and writing a comment; each test creates its own user (`createTestUser` in `helpers.ts`) because the database is not emptied between runs; a 3-second VP9 video (`e2e/fixtures/sample.mp4`, the Chromium of Playwright cannot play H.264) is the uploaded file and, in the CI, the video file of the 2 sample videos (store `e2e-store/`) | NFR-02 and the E2E setup of earlier sprints (PG-48) |
