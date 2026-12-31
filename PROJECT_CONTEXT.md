# StudyBuddy: Project Context (handoff for a new chat)

Last updated: 30 Dec 2026. Paste this whole file at the start of a new chat and say "continue from section 12".
This file contains NO secrets. Never add passwords, API keys, JWT secrets or GitHub tokens to it.

---

## 1. Who the user is and how to work with him
- GitHub: MohammedShaikhAzeem. Lives in Bengaluru, India (IST). Windows machine.
- Goal: become a really good full stack developer. This is his first time designing a DB, an API and an app end to end.
- Knows: Java, MySQL (basic to intermediate), React (comfortable, wants a brush-up). Does not know Node.
- Tools: Spring Tool Suite (STS) 4.31.0, Java 17, MySQL 8.0.37 + Workbench, Postman, Node v22.17.0 (harmless EBADENGINE warnings), Git/GitHub, VS Code for React.
- Free plan, not financially stable: use FREE tiers only.
- How he likes to work:
  - Slow, step by step, full control. Teach the thinking process, not only code.
  - Wants exact click paths (STS menus, Postman tabs, cmd commands). Short plain explanations.
  - When he says "just answer this", answer only that. When he says "discuss first", discuss before designing or coding.
  - Commits to GitHub after every feature. Version 1 = what was planned; new ideas go to a version 2 list.
  - He tests every endpoint in Postman and reports results. Ask him for results before moving on.
  - Common slips: forgetting to create a file from an earlier message, wrong package, wrong Postman body type. Check these first when he reports errors.

## 2. The product
StudyBuddy: an AI mentor web app for students (and anyone) who have no personal mentor. Mentor style: realistic, friendly, NO sugarcoating, human not AI-sounding, English only. If the student corrects the mentor and the mentor was wrong, it admits plainly and gives the accurate answer. If the mentor is right it holds its ground politely.

Differentiator vs a plain chatbot: continuity and accountability (stored goal, fixed roadmap, daily goals, streak, chat memory).

### Version 1 scope (built in this order)
1. Login/signup (phone number is the unique ID) 2. AI chat 3. Ultimate goal + roadmap + daily goals 4. Daily streak 5. Date/time awareness 6. Resource upload.

### Version 2 list (do NOT build in v1)
- Clickable "Prepare" on each roadmap step
- Mentor reads the student's uploaded notes and quizzes them
- Selectable country code on login (currently fixed +91)
- Voice input in chat
- "1 hour of study" streak rule (needs a study timer; enum value STUDY_TIME already exists)
- Minimum number of daily goals before a streak counts (today a single tiny goal keeps the streak)
- Search through chat history
- React Native mobile app (backend stays the same)
- Streaming replies, Google/other login, Figma prototype (optional)

## 3. Tech stack and repo
- Backend: Spring Boot 4.0.8 (Maven), Java 17, Spring Web, Spring Data JPA, Spring Security, MySQL driver, Lombok (installed into STS via lombok.jar), DevTools, jjwt 0.12.6 (api, impl, jackson).
- DB: MySQL, database `studybuddy`, `spring.jpa.hibernate.ddl-auto=update` (tables created from entities).
- AI: Google Gemini API (free tier), model `gemini-3.5-flash-lite`.
- Frontend: React (Vite, JavaScript, ESLint) + react-router-dom + plain CSS (NO Tailwind).
- Docker is planned. Deployment platform undecided (candidates: Render/Railway for backend, Vercel for frontend, a free MySQL host). Decide at the end.
- Repo: github.com/MohammedShaikhAzeem/studybuddy, local folder `D:\studybuddy\studybuddy\` containing `backend\` and `frontend\`. LICENSE MIT. GitHub token is a classic PAT set to 90 days (regenerated Dec 2026, so it expires around March 2027). He stores it via `git remote set-url origin https://user:TOKEN@github.com/...` in cmd.
- STS workspace is `D:\Spring Projects`; the backend project was moved to `D:\studybuddy\studybuddy\backend` and re-imported (lesson learned: create projects inside the repo folder from day one).

## 4. Backend structure (`com.studybuddy.backend`)
Packages: controller, service, repository (interfaces), entity, dto, security, config, exception.
- entity: User, UltimateGoal, RoadmapStep (enum Status NOT_STARTED/IN_PROGRESS/COMPLETED), DailyGoal, Streak (enum Reason GOALS_COMPLETED/STUDY_TIME, unique user+date), ChatSession, ChatMessage (table `messages`, enum Sender USER/AI), StudyResource (table `resources`).
- security: JwtUtil (secret and expiry read from properties), JwtAuthFilter (reads `Authorization: Bearer`, sets phone number as the principal).
- config: SecurityConfig (CSRF off, stateless, `/api/auth/**` and `/error` public, everything else authenticated, BCrypt, CORS bean reading `app.cors-allowed-origins`).
- exception: ApiException(HttpStatus, message) and GlobalExceptionHandler (ApiException -> its status with `{"error": "..."}`; other RuntimeException -> 400; MaxUploadSizeExceeded -> 413). Older services still throw plain RuntimeException (becomes 400). New code uses ApiException.
- Pattern everywhere: Controller -> Service -> Repository -> Entity, DTOs for input/output. The current user is read with `SecurityContextHolder.getContext().getAuthentication().getName()` (the phone number). Every service checks ownership before touching a record.

## 5. Database (8 tables, all created and working)
- users(id, phone_number UNIQUE, full_name, password_hash, created_at)
- ultimate_goals(id, user_id, title, is_active, created_at). Only one active goal per user; setting a new one deactivates the old (@Transactional).
- roadmap_steps(id, goal_id, step_order, title, description, status). One row per step (decided deliberately). Generated by Gemini ONCE per goal, then stored so wording never changes.
- daily_goals(id, user_id, title, subject, is_completed, goal_date, completed_at). "Today" is filtered by goal_date = today. No midnight cleanup job built (not needed; old rows are simply not shown).
- streaks(id, user_id, streak_date, reason, current_streak, longest_streak). One row per earned day. A streak is earned automatically when ALL of today's daily goals are completed. Current streak is 0 if the last earned day is older than yesterday; longest is kept.
- chat_sessions(id, user_id, title, started_at, last_message_at). Title auto-set from the first message.
- messages(id, session_id, sender, content, sent_at)
- resources(id, user_id, file_name, file_type, file_path, file_size, subject, uploaded_at)
Design rules decided: calculate instead of store where possible (progress %, streak count). Phone number is the primary identity. No `last_active_at`.

## 6. API endpoints (all built and tested in Postman; all need a Bearer token except auth)
- POST /api/auth/register, POST /api/auth/login -> `{token, fullName, phoneNumber}`. 409 on duplicate phone, 401 with a generic message on bad login.
- GET /api/users/me
- POST /api/ultimate-goals {title}, GET /api/ultimate-goals/active (404 if none), GET /api/ultimate-goals/history
- POST /api/roadmap-steps/generate/{goalId} (idempotent: returns stored steps if they exist), GET /api/roadmap-steps/{goalId}, PUT /api/roadmap-steps/{stepId}/status {"status":"COMPLETED"} (completing a step makes the next one IN_PROGRESS)
- POST /api/daily-goals {title, subject}, GET /api/daily-goals/today, PUT /api/daily-goals/{id}/complete (also triggers the streak when all done), DELETE /api/daily-goals/{id}
- GET /api/streaks/me -> {currentStreak, longestStreak, earnedToday, weekDates}
- POST /api/chat/sessions, GET /api/chat/sessions, GET and POST /api/chat/sessions/{id}/messages (POST body {content}, max 2000 chars; replies with the AI message)
- POST /api/resources/upload (multipart: `file`, optional `subject`; allowed pdf, doc, docx, ppt, pptx, png, jpg, jpeg; max 10MB), GET /api/resources, GET /api/resources/search?q=, GET /api/resources/{id}/download, DELETE /api/resources/{id}
- GET /api/dashboard -> {fullName, currentStreak, goalsDone, goalsTotal, aiSessions, resources, ultimateGoal, roadmapProgressPercent}
Intentionally NOT built: logout endpoint (frontend just deletes the token), `/daily-goals/clear`, `/streaks/mark` (marking is automatic and server side so it cannot be faked).

## 7. AI (Gemini) setup and lessons
- GeminiService: URL and key come from properties; key sent in the `x-goog-api-key` header (never in the URL). `generate(system, text)` and `generateFromContents(system, contents)` plus static `turn(role, text)`. Retries once after 2s on 503/429/timeout, 20s read timeout, then returns a friendly 503 "The mentor is busy right now...".
- Do NOT add `thinkingConfig`/`thinkingBudget` to the request: it caused a 400 INVALID_ARGUMENT on the Lite model.
- Model history: gemini-2.5-flash is closed to new users; gemini-3.8-flash worked but its free limit is 5 requests/minute and only 20/day. Chosen: gemini-3.5-flash-lite (free tier 15 requests/min, 500/day, shared by the WHOLE project). Backup: gemini-3.1-flash-lite. Check the AI Studio "Rate Limit" page to see limits. Model names change often: the URL is only in `application.properties`.
- Free-tier data may be used by Google to improve products: move to a privacy-safe/paid setup before real students use the app.
- Postman tip: the earlier 401 "OVERLOADED_CREDENTIALS" was caused by a leftover Bearer token on the request.
- Two prompts exist. (a) ROADMAP_PROMPT inside RoadmapService (asks for lines `Step title | one sentence`, parsed defensively). (b) `MentorPrompt.build(name, goal, step, dailyGoals, streak)` in the service package, used as the system instruction in ChatService along with the last 20 messages. The user said to keep the current mentor prompt for now and revisit it later. The older Phase 1 prompt files are only reference.
- Chat flow: load last 20 messages -> build system prompt from DB data -> call Gemini -> only then save the user message and the AI reply (no half-saved chats).

## 8. Configuration (properties live in `application.properties`, which is NOT in git)
Keys used: spring.datasource.*, gemini.api.key, gemini.api.url, jwt.secret, jwt.expiration-ms (24h), app.upload-dir=uploads, spring.servlet.multipart max sizes 10MB, app.cors-allowed-origins=http://localhost:5173,http://localhost:3000.
- `application.properties` was once public on GitHub and was then untracked (`git rm --cached` + .gitignore). Its old history still contains the old MySQL password and the old hardcoded JWT secret. CONFIRM the MySQL password was changed and the JWT secret rotated.
- An `application.properties.example` with fake values is optional and may not exist yet.
- `backend/uploads/` must stay out of git. In Docker, uploads need a mounted volume.
- Frontend: `frontend/.env` with `VITE_API_URL=http://localhost:8080` (ignored by git), plus `.env.example`. Restart `npm run dev` after editing it.

## 9. Frontend design system (from the approved wireframes)
Look: clean, minimal, white and grey with dark grey (#2C2C2A) as the main dark color, light grey page background, subtle 1px borders, rounded cards (12px) and buttons (8px). Small colored tags for subjects. Dashboard style with widgets/cards.
CSS variables in `index.css`: --bg #f5f5f3, --surface #fff, --border #e0dfd8, --border-strong #d3d1c7, --field #f8f8f6, --ink #2c2c2a, --muted #888780, --muted-strong #5f5e5a, --accent-bg #f1efe8, --danger #a32d2d, --danger-bg #fcebeb.
Layout: left sidebar (200px) with logo "StudyBuddy", nav items **Dashboard, AI Mentor, Goals & Roadmap, Resources** (active item dark pill, white text), and at the bottom a user row (initials avatar, name, phone, settings icon). Page header with a greeting and today's date.

Screens:
1. **Login/Signup** (built): card with logo, Login/Sign up tabs, +91 phone field, password; signup adds full name and confirm password. Phone is 10 digits.
2. **Dashboard**: greeting ("Good morning, Name", date, streak line); 4 stat cards (day streak, goals done x/y, AI sessions, resources); AI Mentor chat preview with input; "This week's streak" widget (M T W T F S S, filled = earned) with big streak count; Today's goals list with checkboxes and subject tags; Recent resources. Search icon (top right) only searches uploaded resources; bell icon for notifications.
3. **AI Mentor chat**: header (mentor avatar, "StudyBuddy AI Mentor", status), history and new chat buttons; chip bar of past sessions; messages (mentor left, student right with initials avatar, timestamps); suggestion chips on a new chat ("Help me study a topic", "Set a new goal", "Review my roadmap", "Explain a concept"); input with paperclip, mic (v2), send; hint "StudyBuddy remembers your past conversations and goals". Need a "typing..." indicator (Gemini can take a few seconds).
4. **Goals & Roadmap** (one page, NO toggle tabs): header with "Set ultimate goal" button; dark banner showing the ultimate goal + overall progress %; two columns: Today's goals (date, "Add daily goal" button, progress bar, checkable items with subject tags and completed time) and Roadmap (vertical timeline: done = filled dot, current = arrow, upcoming = grey; each step has a status tag and a "Prepare" tag that is just a label for v1). Roadmap is AI generated once per ultimate goal; changing the goal creates a new roadmap and the old one becomes inactive.
5. **Resources**: header with Upload button; drag and drop zone with accepted types; search bar + filter chips (All, PDF, Docs, Images); grid of file cards (colored type icon, name, size, upload date, subject tag, download, three-dot menu). Download needs the token, so React must fetch the file with the Authorization header and save the blob (a plain `<a href>` will not work).

## 10. Frontend status
Done (written, awaiting his test results): Vite + React JS + ESLint, react-router-dom installed, starter files cleaned. Files: `src/api/client.js` (fetch wrapper, token in localStorage under `studybuddy_token`, global handler for expired tokens: a 401, or a 403 with no error body, logs out), `src/api/auth.js`, `src/context/AuthContext.jsx` (user, login, register, logout), `src/pages/Login.jsx`, `src/pages/Dashboard.jsx` (TEMPORARY placeholder printing the dashboard JSON), `src/App.jsx` (ProtectedRoute/PublicOnlyRoute; routes /login, /dashboard), `src/main.jsx`, `src/index.css`.
Test checklist he was given: login page shows first; signup lands on dashboard; refresh stays logged in; logout works; wrong password and duplicate number show the right messages; check DevTools Console for CORS errors.
Planned folders: api/, context/, components/, pages/.

## 11. Known gotchas and fixes (so they are not repeated)
- Spring Security returns 403 instead of the real error unless `/error` is permitted (already done).
- A double slash in a URL (`localhost:8080//api/...`) gives a 400 with no message.
- Postman: login POST needs Body > raw > JSON; upload needs Body > form-data with the key type switched to File and the key named `file`; use a new tab with Auth set to No Auth for Google calls; tokens last 24h (log in again, and old tokens die when the JWT secret changes).
- STS: errors like "undefined method getX" mean Lombok is not active (fixed by running lombok.jar); package line must match the folder; repositories must be created as Interfaces; run "Maven > Update Project" after pom changes.
- Git: LF/CRLF warnings on Windows are harmless. `git status` before committing to make sure `application.properties` and `uploads/` never appear.
- Editing the DB by hand: Workbench safe mode needs updates by primary key.
- Spring Boot 4.0.8 + jjwt: old jjwt 0.11.5 caused ClassNotFound; use 0.12.6 and the new builder/parser API.
- Daily goal and streak use `LocalDate.now()` (server timezone): set the server timezone when deploying so "today" matches India.

## 12. What is left, in order
1. Confirm the frontend login/signup test results; then build the sidebar layout and the real Dashboard (use GET /api/dashboard, /api/daily-goals/today, /api/streaks/me).
2. AI Mentor chat page, Goals & Roadmap page (set goal -> generate roadmap with a "building your roadmap..." loader, daily goals, step status), Resources page (upload, list, search, token-based download, delete).
3. Backend polish: validate registration (blank name, phone format, password length); optional `application.properties.example`; confirm MySQL password changed and JWT secret rotated.
4. Docker: Dockerfiles for backend and frontend, docker-compose with MySQL and a volume for `uploads`; environment variables instead of the properties file.
5. Deployment (choose a platform then), set CORS to the live frontend URL, set `VITE_API_URL`, server timezone Asia/Kolkata.
6. Before real users: privacy-safe AI tier, rate limit awareness (500 requests/day shared), HTTPS.
7. Later: version 2 list, React Native mobile app.
