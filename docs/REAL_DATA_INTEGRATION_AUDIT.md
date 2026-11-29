# DevSphere 2.0 — Real Data Integration Audit

**Date:** 2026-11-28  
**Scope:** Frontend sample/mock data audit + backend/API/database readiness mapping.  
**Mode:** Audit only. No sample data removed, no frontend redesign, no Swing changes, no MySQL changes, no fake APIs/credentials, no implementation started.

## Sources inspected

- Frontend: `frontend/src/lib/mock-data.js`, `mock-repository.js`, `mock-session-store.js`, `api/client.js`, `components/app-shell.js`, `components/heatmap.js`, `features/*.js`, `app/**/page.js`, `layout.js`.
- Backend: `backend/src/main/java/com/devsphere/backend/controller/*`, `config/SecurityConfiguration.java`, `dto/ApiDtos.java`, `service/*`, `resources/application*.properties`, `backend/README.md`.
- Docs: `docs/MIGRATION_AUDIT.md`, `docs/NEW_ARCHITECTURE.md`, `docs/API_PLAN.md`, `docs/LIVE_DATABASE_INVENTORY.md`, `docs/FRONTEND_IMPLEMENTATION_REPORT.md`, `docs/BACKEND_IMPLEMENTATION_REPORT.md`, `docs/API_CONTRACT.md`.

## Executive summary

The frontend is still a **mock-data preview**. Nearly all user-visible data is static/sample or browser-session demo state. The backend already contains substantial REST/controller/service code for auth, profiles, projects/members, files, issues/comments/activity, contributions, leaderboard, and project analytics; however, **live MySQL connectivity/schema is unverified** and the frontend is **not wired** to these APIs. Integration requires replacing mock repositories/session stores with real API calls, adding auth/session/CSRF-aware data flows, handling loading/error/empty states, and verifying DB schema/credentials before any live claims.

## 1. Sample data inventory (requested categories)

| Category | What exists | Location(s) | Used by |
|---|---|---|---|
| 1. Hardcoded sample users | `demoProfile` (Alex Morgan, @alexmorgan, email, skills, socials, completion 82). Mock members: Jamie Lee, Sam Kim, Riley West, Morgan Taylor. Leaderboard users incl. current user. Assignee options hardcoded. App-shell user/workspace labels and profile strength 82%. | `frontend/src/lib/mock-data.js`; `features/profile.js`; `features/issues.js` (assignee select/options); `features/projects.js` (member details/initials AM/JL/SK/RW); `components/app-shell.js` | Profile, dashboard, project details, issues create/detail, leaderboard, shell |
| 2. Hardcoded projects | 4 projects (`p-101 Orbit UI`, `p-102 Goodnotes`, `p-103 Fieldnotes`, `p-104 Relay`) with status/category/tech/progress/members/issue/file counts/updated/accent/github. | `mock-data.js` (`mockProjects`); `mock-repository.js`; `features/projects.js`; `features/dashboard.js`; `components/app-shell.js` (sidebar project shortcuts) | Dashboard, Projects list/detail, Files, Issues project select, shell shortcuts |
| 3. Hardcoded issues & comments | 8 issues `DS-142..DS-135` with projectId, type, priority, status, assignee, description, timestamps, some comments. Hardcoded "Alex Morgan created this issue" activity in detail. | `mock-data.js` (`mockIssues`); `mock-repository.js`; `features/issues.js`; `features/dashboard.js` | Issues list/detail, Dashboard attention |
| 4. Hardcoded contributions & heatmap | `mockContributionBreakdown`, score 1620/248/12-day streak, heatmap generated deterministically by `createMockHeatmap()` (seeded, not real). Contribution timeline uses `mockActivities`. | `mock-data.js`; `mock-repository.js` (`getContributionData`/`getDashboardData`); `features/contributions.js`; `features/dashboard.js`; `components/heatmap.js` | Contributions, Dashboard |
| 5. Hardcoded team members | `mockProjectMembers` per project; member counts/avatars on project cards/details; assignee names in issue forms; leaderboard people. | `mock-data.js`; `features/projects.js`; `features/issues.js`; `components/app-shell.js` | Projects, Issues, Leaderboard |
| 6. Hardcoded dashboard statistics | Stat cards: Active projects 4, Issues resolved 34, Contribution score 1,620, Team members 9. "Monday, November 23, 2026", streak, score breakdown bars, "Needs your attention". | `features/dashboard.js` | Dashboard |
| 7. Temporary mock API/local state | `mock-repository.js` query layer; `mock-session-store.js` uses `sessionStorage` key `devsphere-preview-records` for demo projects/issues; local `useState` for create/edit/status/comment/file rename/delete/profile edits. `api/client.js` exists but unused by features. | `mock-repository.js`; `mock-session-store.js`; all feature files; `lib/api/client.js` | All pages |
| 8. Simulated login/registration | Forms validate locally; submit shows warning notices; no credentials sent/stored; social sign-in/password reset are demo notices. | `features/auth.js`; `app/login/page.js`; `app/register/page.js` | Login/Register |
| 9. Sample file/upload interactions | Mock file records; file picker creates local-only list entries with fake metadata; download shows notice; rename/delete mutate local state only; no bytes uploaded/downloaded. | `mock-data.js` (`mockFiles`); `mock-repository.js` (`getProjectFiles`); `features/project-files.js` | Project files page |
| 10. Preview/Demo/Sample banners/indicators | App shell persistent warning: "Preview data... temporary sample data..." + "Demo workspace" badge + notices. Auth footer "Frontend demo only". Profile "Public profile preview/Preview". Contributions "Sample leaderboard...". Issues/files/projects notices "browser demo only / not persisted / mock file records". | `components/app-shell.js`; `features/auth.js`; `features/profile.js`; `features/contributions.js`; `features/issues.js`; `features/project-files.js`; `features/projects.js` | Global/all affected pages |

## 2. Per-module integration report

| Module | Current sample data location | Components using data | Required backend API (existing/planned) | Required DB entities (verify against live DB) | Required frontend changes | Dependencies/blockers |
|---|---|---|---|---|---|---|
| App shell / navigation | Hardcoded workspace name, user Alex Morgan, profile strength 82%, project shortcuts p-101..103, issues badge "8", demo notices. | `components/app-shell.js`, `app/layout.js` | `GET /api/auth/me`, `GET /api/projects?page=&size=`, optional issue count/summary endpoint or derive from issues; profile completion from `GET /api/profiles/me`. | `users`, `projects`, `project_members`, `issues` (counts) — **verify live schema**. | Replace static user/workspace/project/badge with authenticated API state; add auth guard/redirect; remove demo banner/badges when live; handle loading/error. | Auth/session strategy; CORS/CSRF; live DB unverified; no dedicated nav-summary endpoint (can compose). |
| Authentication (login/register/logout) | Local form validation + warning notices; no API calls. | `features/auth.js`, `app/login/page.js`, `app/register/page.js` | Existing: `POST /api/auth/register`, `POST /api/auth/login`, `POST /api/auth/logout`, `GET /api/auth/me`, `GET /api/auth/csrf`. | `users` (`password_hash`, username/email uniqueness) — **verify**. | Wire forms to API client with CSRF/cookies; handle 400/401/409/503; post-login redirect; session bootstrap; logout action; remove demo notices. | DB credentials/connectivity unverified; BCrypt compatibility must be validated on real hashes; password policy alignment (backend 72 UTF-8 bytes). |
| Profile / skills / visibility | `demoProfile`, local edit state, fake completion/public preview. | `features/profile.js`, `lib/mock-data.js` | Existing: `GET/PUT /api/profiles/me`, `GET/PUT /api/profiles/me/skills`, `GET /api/profiles/{username}`. | `users` profile columns/visibility — **verify columns exist in live DB**. | Load/save profile via API; map fields (`title` UI vs `professionalHeadline` API); parse skills text; show real completion; implement public profile route/visibility behavior; remove preview-only messaging. | Live schema may miss profile columns; public-profile privacy policy decision; no image/avatar upload endpoint. |
| Dashboard | `getDashboardData()` aggregates mock profile/projects/activities/issues/heatmap; hardcoded stats/date/streak. | `features/dashboard.js`, `mock-repository.js`, `mock-data.js` | Compose: `/api/auth/me` or `/api/profiles/me`, `/api/projects`, `/api/issues?`, `/api/contributions/me`, `/api/contributions/me/recent`, `/api/contributions/me/heatmap`, `/api/analytics/projects/{id}` or add `/api/analytics/me` (optional, not implemented). | `users`, `projects`, `project_members`, `issues`, `contribution_activities`, `issue_activity` — **verify**. | Replace mock aggregation with parallel API fetches; compute/receive real stats; real date; handle empty/new-user states; remove hardcoded cards. | No `/api/analytics/me`; N+1 risk for per-project analytics; auth required; DB unverified. |
| Projects & members | `mockProjects`, `mockProjectMembers`, demo project creation in sessionStorage, local edit/notice. | `features/projects.js`, `mock-repository.js`, `mock-session-store.js` | Existing: `GET/POST /api/projects`, `GET/PUT/DELETE /api/projects/{id}`, `GET/POST /api/projects/{id}/members`, `DELETE /api/projects/{id}/members/{userId}`. | `projects`, `project_members`, `users` — **verify**. | Replace mock repo/store with API CRUD; map status enums (`On hold` UI vs `ON_HOLD`); member add/remove UI; real member list; permission-aware actions; pagination/filter server-side. | Member identity lookup UX (backend takes usernameOrEmail); owner-only actions; project delete cascade/retention; DB unverified. |
| Project files | `mockFiles`, local selected-file metadata, fake download/rename/delete notices. | `features/project-files.js`, `mock-repository.js` | Existing: `GET/POST /api/projects/{projectId}/files`, `GET/PUT/DELETE /api/projects/{projectId}/files/{fileId}`, `GET/PUT /content`. Multipart upload. | `project_files`, `projects`, `project_members`, `users`; filesystem storage — **verify DB and storage root**. | Use multipart upload/download with auth+CSRF; show real metadata; implement download blob/attachment; handle 413/415/403; progress/errors; remove local-only notices. | Storage path/permissions/backup unverified; large file/CSRF/multipart config; no virus scanning; download auth via cookie. |
| Issues, comments, activity | `mockIssues` with embedded comments; demo issue create in sessionStorage; local status/comment updates; hardcoded assignees/activity. | `features/issues.js`, `mock-repository.js`, `mock-session-store.js` | Existing: `GET /api/issues`, `POST/GET /api/projects/{projectId}/issues`, `GET/PATCH /api/issues/{issueId}`, `GET/POST /api/issues/{issueId}/comments`, `GET /api/issues/{issueId}/activity`. | `issues`, `issue_comments`, `issue_activity`, `projects`, `project_members`, `users` — **verify**. | Replace mock/demo store with API; load assignees from project members; map enums/status transitions; real comments/activity; pagination/filter; optimistic or reload after mutation. | Issue IDs in UI are `DS-*` mock format vs numeric DB IDs; assignee/member lookup; status transition rules; DB unverified. |
| Contributions / heatmap / leaderboard / analytics | `mockContributionBreakdown`, `mockLeaderboard`, `mockAnalytics`, `mockActivities`, `createMockHeatmap()` deterministic. | `features/contributions.js`, `mock-repository.js`, `mock-data.js`, `components/heatmap.js` | Existing: `GET /api/contributions/me`, `/me/recent`, `/me/heatmap?from=&to=`, `GET /api/leaderboard?projectId=`, `GET /api/analytics/projects/{projectId}`. Missing optional: `/api/analytics/me`. | `contribution_activities`, `users`, `projects`, `issues` — **verify**. | Fetch real contribution/leaderboard/analytics; adapt heatmap to API day format; remove seeded generator; handle privacy/redaction; project selector for analytics. | Leaderboard privacy/product decision; project analytics requires projectId/member; heatmap date range semantics; DB unverified. |

## 3. API integration design (proposed mapping)

| Domain | Frontend current source | Backend endpoint (current/proposed) | Status | Notes |
|---|---|---|---|---|
| Auth | `features/auth.js` simulated | `GET /api/auth/csrf`, `POST /api/auth/register`, `POST /api/auth/login`, `POST /api/auth/logout`, `GET /api/auth/me` | **Exists in backend** | Wire frontend; add session bootstrap/route protection. |
| User profile | `demoProfile`, local edits | `GET/PUT /api/profiles/me` | **Exists** | Map `title`->`professionalHeadline`; add loading/error. |
| Skills | `demoProfile.skills`, comma-separated | `GET/PUT /api/profiles/me/skills` | **Exists** | Legacy free-form text; no normalized skill table. |
| Public profile | Preview card/link only | `GET /api/profiles/{username}` | **Exists** | Private returns 404; decide public route/UI. |
| Projects | `mockProjects`, demo create/edit | `GET/POST /api/projects`, `GET/PUT/DELETE /api/projects/{projectId}` | **Exists** | Add pagination/filter/sort as needed. |
| Project memberships | `mockProjectMembers`, hardcoded details | `GET/POST /api/projects/{projectId}/members`, `DELETE /api/projects/{projectId}/members/{userId}` | **Exists** | Need member picker/search UX; backend expects usernameOrEmail. |
| File management | `mockFiles`, local picker/rename/delete | `GET/POST /api/projects/{projectId}/files`, `GET/PUT/DELETE /api/projects/{projectId}/files/{fileId}`, `GET/PUT .../content` | **Exists** | Multipart + CSRF + cookie auth; secure download. |
| Issues | `mockIssues`, demo create/status | `GET /api/issues`, `POST/GET /api/projects/{projectId}/issues`, `GET/PATCH /api/issues/{issueId}` | **Exists** | Map DS-* IDs to numeric IDs; status transition validation server-side. |
| Issue comments | embedded `issue.comments`, local add | `GET/POST /api/issues/{issueId}/comments` | **Exists** | Add pagination if needed. |
| Issue activity | hardcoded detail text | `GET /api/issues/{issueId}/activity` | **Exists** | Render activity timeline. |
| Contributions | mock summary/breakdown | `GET /api/contributions/me` | **Exists** | Confirm breakdown shape matches UI. |
| Recent activity | `mockActivities` reused | `GET /api/contributions/me/recent` | **Exists** | Dashboard/contributions timeline can use it. |
| Heatmap | `createMockHeatmap()` seeded | `GET /api/contributions/me/heatmap?from=&to=` | **Exists** | Adapt response `{date,count,points,activityTypes}` to heatmap levels. |
| Leaderboard | `mockLeaderboard` | `GET /api/leaderboard?projectId=&page=&size=` | **Exists** | Privacy/redaction/product rules required. |
| Project analytics | `mockAnalytics` static | `GET /api/analytics/projects/{projectId}` | **Exists** | Member-only; compose for dashboard. |
| Dashboard/me analytics | hardcoded stats | `GET /api/analytics/me` | **Missing (optional in plan)** | Compose from existing endpoints initially; add only if approved. |
| Workspace/notifications/settings | hardcoded shell actions | None planned | **Missing / out of scope** | Keep UI minimal; avoid inventing backend. |

## 4. Important restrictions check

- No sample/mock data deleted or replaced. **Observed.**
- No frontend redesign. **Observed.**
- No Java Swing app changed. **Observed.**
- No MySQL modified. **Observed.**
- No database tables invented and no DB connectivity claimed. **Observed; live DB unverified.**
- No credentials exposed. **Observed.**
- No fake APIs implemented. **Observed.**
- No automatic next-phase implementation. **Observed; audit only.**

## 5. Final report

### 1) How much sample data exists
- **Centralized mock data:** 1 demo profile, 4 projects, 7 project files, 4 project member groups, 8 issues, 4 activities, 4 leaderboard entries, 4 contribution breakdown rows, 3 analytics cards, 1 deterministic 53x7 heatmap generator.
- **Session/demo state:** 2 browser-persisted demo collections (`projects`, `issues`) in `sessionStorage`.
- **Hardcoded UI data:** dashboard stat cards/date/streak/score bars, shell user/workspace/project shortcuts/badges, auth placeholders/notices, issue assignee options, static project member details in detail page.
- **Preview/demo indicators:** global banner + demo badge + multiple page-level notices.

### 2) Which files contain it
- **Core mock sources:** `frontend/src/lib/mock-data.js`, `frontend/src/lib/mock-repository.js`, `frontend/src/lib/mock-session-store.js`.
- **Feature consumers:** `frontend/src/features/dashboard.js`, `profile.js`, `projects.js`, `project-files.js`, `issues.js`, `contributions.js`, `auth.js`.
- **Shell/layout/UI:** `frontend/src/components/app-shell.js`, `frontend/src/components/heatmap.js`, `frontend/src/app/layout.js`.
- **Unused integration helper:** `frontend/src/lib/api/client.js` (real client shape, not wired to features).

### 3) Which APIs are missing
- Most core APIs already exist in backend controllers/contract: auth, profiles/skills, projects/members, files, issues/comments/activity, contributions/recent/heatmap, leaderboard, project analytics.
- **Potentially missing/optional:** `GET /api/analytics/me` (optional in API plan; not implemented). 
- **Not present/not planned but implied by UI:** notifications, workspace switching, settings persistence, avatar upload, password reset/social login, member search endpoint, dashboard aggregate endpoint. These should be treated as product decisions, not assumed.

### 4) What backend work is required
- Verify/refactor backend against **live MySQL schema** before integration; current JDBC mappings are provisional.
- Confirm env/secret configuration and DB connectivity in approved environment; no DDL/migrations.
- Add/adjust DTOs/endpoints only where approved (e.g., analytics/me, member lookup) after inspecting existing implementation.
- Harden auth/session/CORS/CSRF for real frontend origin and deployment.
- Add integration tests against verified test DB/fixtures where allowed; current tests are mostly unit/Mockito.
- Validate file storage root, permissions, size/type enforcement, and cleanup behavior.

### 5) What database schema needs verification
- Tables/entities from source-declared schema: `users`, `projects`, `project_members`, `project_files`, `issues`, `issue_comments`, `issue_activity`, `contribution_activities`.
- Verify actual columns/types/nullability/defaults/enums/indexes/FKs/cascades, especially profile columns on `users`, issue enums/statuses, contribution `event_key` uniqueness, file metadata fields, and timestamp semantics.
- Verify data integrity: row counts, orphans, duplicates, enum distributions, password hash formats/costs (no hash exposure), storage metadata-to-file consistency.
- **Live DB inventory is currently blocked/unverified** (`DEVSPHERE_DB_USER`/`DEVSPHERE_DB_PASSWORD` missing in prior audit).

### 6) Recommended implementation order
1. **Approve & perform read-only live DB/storage inventory** (credentials via approved env/secret; no DDL/DML). 
2. **Stabilize backend foundation for integration**: env config, CORS/CSRF/session, health + DB-readiness checks, confirm mappings against live schema.
3. **Auth first**: wire register/login/logout/me/CSRF; establish frontend session bootstrap and protected routes.
4. **Profiles/skills**: replace `demoProfile`; map fields; handle visibility.
5. **Projects/members**: replace mock projects and session demo records; real CRUD and membership.
6. **Issues/comments/activity**: replace mock issues/comments; wire status transitions and assignees.
7. **Files**: multipart upload/download/metadata/content replace; validate storage.
8. **Contributions/heatmap/leaderboard/analytics**: wire real endpoints; remove seeded heatmap and static stats.
9. **Cleanup**: remove mock-data/repository/session-store, preview banners, hardcoded shell values; add loading/empty/error states and end-to-end tests.

**Audit complete. No implementation performed. Awaiting approval before next phase.**
