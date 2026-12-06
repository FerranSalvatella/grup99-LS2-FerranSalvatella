# Development guide

How to set up, run, test and build ProTube locally. For the assignment rules see [README.md](./README.md), and for
the MVP spec see [REQUIREMENT.md](./REQUIREMENT.md).

## Repository layout

| Folder                   | What it is                                                                 |
|--------------------------|----------------------------------------------------------------------------|
| `backend/`               | Spring Boot 3.3 REST API (Java 21, Maven). Serves `/api/**` and `/media/**` |
| `frontend/`              | React 19 + TypeScript SPA (Vite)                                           |
| `tooling/videoGrabber/`  | Python script that downloads sample videos into the video store folder     |
| `resources/`             | Images for the docs and `video_list.txt` (input for the video grabber)     |
| `.run/`                  | Shared IntelliJ IDEA run configurations                                    |
| `prompts/`               | Approved AI prompts (see the "Usage of AI" section of the README)          |

## Quick start with Docker only (recommended)

If installing the toolchain below gives you trouble, you only need [Docker Desktop](https://www.docker.com/products/docker-desktop/)
(plus VS Code with the *Dev Containers* extension for option B). By default both options use the `store/` folder at the
repo root as the video store (gitignored: fill it with videoGrabber). Set `ENV_PROTUBE_STORE_DIR` on the host to use a different folder.

```bash
docker compose run --rm videograbber   # once: fills store/ with sample videos (needs internet)
```

**A. Run the whole app in Docker** (as the teacher will run it, see `DELIVERY.md`):

```bash
docker compose up --build         # http://localhost:8080 (prod profile: backend + built frontend, PostgreSQL from `db`)
```

After changing code, run the same command again: `--build` builds the image with the new code.

**B. Develop inside a dev container** (Corretto 21 + Node 22 preinstalled): open the repo in VS Code and run
*Dev Containers: Reopen in Container* (IntelliJ: open `.devcontainer/devcontainer.json` and use the gutter icon; also works
in GitHub Codespaces). Then, in the container terminal:

```bash
cd backend && ./mvnw spring-boot:run   # http://localhost:8080
cd frontend && npm run dev             # http://localhost:5173
```

## Prerequisites (running without Docker)

* **Java 21** exactly (Amazon Corretto 21 recommended; CI uses it). Newer JDKs (23, 25…) are rejected by the build
  with an explanatory message. `JAVA_HOME` (or IntelliJ's Maven runner JRE) must point to it.
* **No Maven install needed**: use the committed wrapper inside `backend/` — `./mvnw` on macOS/Linux/Git Bash,
  `mvnw.cmd` on Windows cmd/PowerShell. It downloads Maven 3.9.12 on first run. The commands below say `mvn`; swap
  in the wrapper.
* **Node.js 22** and npm (CI uses Node 22; the production Maven build downloads Node v22.12.0 on its own).
* **Python 3, `yt-dlp` and `ffmpeg`** — only if you need to generate the sample videos.

## 1. Generate the video store

The backend reads videos from a *store* folder: one `.mp4` / `.webp` / `.json` triple per video, produced by the
video grabber. Do this once before running the backend.

```bash
cd tooling/videoGrabber
pip install -r dependencies.txt
python3 main.py --store=/absolute/path/to/videos --id=10 --videos=../../resources/video_list.txt
```

* `--id` is your group id (used to pick the set of videos).
* `--recreate` wipes and regenerates an existing store folder (without it, the script exits if the folder exists).
* Use `python` instead of `python3` on Windows if that's how Python is installed.

## 2. Environment variables

| Variable                           | Needed for              | Description                                                                                      |
|------------------------------------|-------------------------|--------------------------------------------------------------------------------------------------|
| `ENV_PROTUBE_STORE_DIR`            | always                  | Absolute path of the video store folder. **End it with a path separator** (`/` or `\`) — it is used as a `file:` prefix to serve `/media/**`. |
| `ENV_PROTUBE_GOOGLE_CLIENT_ID`     | Google OAuth login      | Google OAuth client id                                                                           |
| `ENV_PROTUBE_GOOGLE_CLIENT_SECRET` | Google OAuth login      | Google OAuth client secret                                                                       |
| `ENV_PROTUBE_DB_HOST`              | `dev` (optional), `prod`| PostgreSQL host. `dev` default: `localhost`                                                      |
| `ENV_PROTUBE_DB`                   | `dev` (optional), `prod`| PostgreSQL database name. `dev` default: `protube`                                               |
| `ENV_PROTUBE_DB_USER`              | `dev` (optional), `prod`| Database user. `dev` default: `protube`                                                          |
| `ENV_PROTUBE_DB_PASS`              | `dev` (optional), `prod`| Database password. `dev` default: `protube`                                                      |

Never commit real secrets. Set them in your shell, your OS, or your (local, uncommitted) IDE run configuration.

```bash
# Linux / macOS
export ENV_PROTUBE_STORE_DIR=/home/me/protube/videos/
```

```powershell
# Windows PowerShell (current session)
$env:ENV_PROTUBE_STORE_DIR = "D:\code\videos\"
```

## 3. Development mode

In development the backend and frontend run as two separate processes:

```
Browser ──► Vite dev server (http://localhost:5173) ──fetch──► Spring Boot (http://localhost:8080/api, /media)
```

### Backend

```bash
cd backend
mvn spring-boot:run
```

* Starts on **http://localhost:8080** with the `dev` profile (active by default through the Maven `dev` profile).
* `dev` uses PostgreSQL and loads initial data (`pro_tube.load_initial_data=true`). Start the database first with
  `docker compose up db`. Data is kept between restarts. See [Using PostgreSQL](#using-postgresql).
* From IntelliJ you can instead use the shared **ProtubeBackApplication** run configuration (`.run/`) — edit its
  environment variables to point to your own store folder.
* CORS is open for `/api/**` and `/auth/**`, so the Vite dev server can call the API directly.

### Frontend

```bash
cd frontend
npm install
npm run dev
```

* Starts on **http://localhost:5173** with hot reload (or use the **frontend [DEV]** IntelliJ run configuration).
* API and media URLs come from `frontend/.env.development`:
  ```
  VITE_API_DOMAIN=http://localhost:8080
  VITE_MEDIA_DOMAIN=http://localhost:8080
  ```
  and are read through `src/utils/Env.ts` (`API_BASE_URL = ${VITE_API_DOMAIN}/api`,
  `MEDIA_BASE_URL = ${VITE_MEDIA_DOMAIN}/media`). To override locally without touching the committed file, create
  `frontend/.env.development.local`.

## 4. Tests, lint and formatting

### Backend

```bash
cd backend
mvn clean verify                          # build + all tests
mvn test -Dtest=ClassName                 # one test class
mvn test -Dtest=ClassName#methodName      # one test method
mvn clean verify -Pcoverage               # tests + JaCoCo report → target/site/jacoco/index.html
```

### Frontend

```bash
cd frontend
npm run test                              # Jest + Testing Library, coverage → coverage/
npx jest path/to/File.test.tsx            # a single test file
npm run lint                              # ESLint
npm run lint-fix                          # ESLint with autofix
npm run format                            # Prettier
```

The MVP requires **more than 50% coverage** on both apps.

### E2E tests (Playwright)

The E2E tests are in `frontend/e2e/` (register and login, play, upload, search and comment; helpers in
`frontend/e2e/helpers.ts`) and run against the **whole app**: PostgreSQL, the backend and the frontend.
Playwright starts the frontend by itself; the database and the backend must be running first.

```bash
# 1. Database (from the repository root)
docker compose up db

# 2. The store of the E2E tests: the 2 sample videos of the tests with a real video file (from the repository root)
#    Linux / macOS:
mkdir -p e2e-store
cp backend/src/test/resources/store/0.json backend/src/test/resources/store/1.json e2e-store/
cp frontend/e2e/fixtures/sample.mp4 e2e-store/0.mp4
cp frontend/e2e/fixtures/sample.mp4 e2e-store/1.mp4
#    Windows PowerShell:
#    mkdir e2e-store; copy backend\src\test\resources\store\*.json e2e-store\
#    copy frontend\e2e\fixtures\sample.mp4 e2e-store\0.mp4; copy frontend\e2e\fixtures\sample.mp4 e2e-store\1.mp4

# 3. Backend with that store (another terminal, from backend/)
#    Linux / macOS:
ENV_PROTUBE_STORE_DIR="$(pwd)/../e2e-store/" ./mvnw spring-boot:run
#    Windows PowerShell:
#    $env:ENV_PROTUBE_STORE_DIR = "$PWD\..\e2e-store\"; .\mvnw.cmd spring-boot:run

# 4. E2E tests (another terminal, from frontend/)
npx playwright install chromium           # only the first time: downloads the browser
npm run e2e                               # runs every test in frontend/e2e/
npx playwright test --ui                  # the same, with a window to watch each step
npx playwright show-report                # opens the report of the last run
```

If `npm run dev` is already running, Playwright uses it instead of starting a new one.
If the database already has videos (from the real store), they are not loaded again: use an empty database
(`docker compose down -v` deletes the data) or check videos that exist in it.

### CI

`.github/workflows/main.yml` runs on every PR and push to `main`:

1. Frontend: `npm ci` → `npm run build` → `npm run test` → `npm run lint`
2. Backend: `./mvnw clean verify -Pcoverage`
3. Uploads both coverage reports as build artifacts.
4. A second job, `e2e`, starts PostgreSQL (GitHub service), the backend with the 2 sample videos of
   `backend/src/test/resources/store/` (copied to `e2e-store/` with the test video `frontend/e2e/fixtures/sample.mp4`)
   and runs `npm run e2e`. If it fails, the Playwright report is uploaded.
5. A third job, `docker`, starts the whole app with `docker compose up --build` and runs `scripts/check-docker-compose.sh`.

Before opening a PR, run the same steps locally so the pipeline stays green.

## 5. Production mode

In production the frontend is bundled **inside** the backend jar and everything is served by Spring Boot from a
single origin (http://localhost:8080). The Maven `prod` profile:

1. Downloads Node/npm into `backend/target/`, runs `npm install` and `npm run build:prod` in `frontend/`.
2. Copies `frontend/dist/` into the jar's `static/` folder.
3. Activates the Spring `prod` profile (`pro_tube.load_initial_data=false`, `ddl-auto=update`).

`frontend/.env.production` leaves `VITE_API_DOMAIN`/`VITE_MEDIA_DOMAIN` empty, so the built SPA calls the API with
relative URLs (`/api`, `/media`) on the same host.

### Run directly with Maven

```bash
cd backend
mvn -Pprod spring-boot:run
```

(IntelliJ: the shared **Production** run configuration does the same.)

### Build and run the jar

```bash
cd backend
mvn -Pprod clean package
java -jar target/protube-back-0.0.1-SNAPSHOT.jar
```

(IntelliJ: the **Create jar** run configuration runs `package` with the `prod` profile.) Remember that
`ENV_PROTUBE_STORE_DIR`, `ENV_PROTUBE_DB_HOST`, `ENV_PROTUBE_DB`, `ENV_PROTUBE_DB_USER` and `ENV_PROTUBE_DB_PASS` must be set in the environment where the jar
runs.

To only preview the production frontend bundle, without the backend: `cd frontend && npm run build:prod && npm run preview`.

### Using PostgreSQL

Both `dev` and `prod` use PostgreSQL (NFR-01 in [REQUIREMENT.md](./REQUIREMENT.md)). Tables are created and updated
by Hibernate (`spring.jpa.hibernate.ddl-auto=update`), so data is kept between restarts.

1. Start the database from the repo root: `docker compose up -d db` (PostgreSQL 16 on port 5432).
2. Run the backend in `dev`. With no `ENV_PROTUBE_DB*` variables it uses the same defaults as `compose.yaml`
   (`localhost`, database/user/password `protube`).
3. Inside the dev container, the database runs on the host: the container sets `ENV_PROTUBE_DB_HOST=host.docker.internal`.

The automated tests do not need PostgreSQL: they use the `test` profile with an in-memory H2 database
(H2 is a test-only dependency, not part of the application).

## 6. Workflow reminders

* `main` is protected: work in a branch and open a Pull Request; it needs at least one approval and all Copilot
  review comments resolved before merging.
* Use [conventional commits](https://www.conventionalcommits.org/en/v1.0.0/#summary) and reference the task
  (`Refs: PG-<number>`). Run `npm install` **once in the repository root**: it turns on a `commit-msg` hook
  (husky + commitlint) that stops commits with a wrong message. See `commitlint.config.js`. The dev container runs
  it automatically. The hook runs where `git commit` runs: if you commit from Windows/macOS outside the container,
  Node.js must be installed there too.
* If AI generated part of a change, mark it in the commit message and reference the prompt from `prompts/` that was
  used (see [prompts/README.md](./prompts/README.md)).
* Setting up the GitHub repository: [docs/GITHUB_SETUP.md](./docs/GITHUB_SETUP.md).

## Troubleshooting

* **`Could not resolve placeholder 'ENV_PROTUBE_STORE_DIR'`** (or `ENV_PROTUBE_DB_USER`, ...): the variable isn't
  set in the environment of the process running the app. IDEs usually need a restart to pick up new OS-level
  variables.
* **Videos list loads but thumbnails/videos 404**: check that `ENV_PROTUBE_STORE_DIR` ends with a path separator and
  points to the folder containing the `.mp4`/`.webp` files.
* **Frontend can't reach the API in dev**: make sure the backend is running on port 8080, or adjust
  `VITE_API_DOMAIN` in `.env.development.local`.
* **Port already in use**: change `server.port` (backend) or run `npm run dev -- --port 5174` (frontend).
