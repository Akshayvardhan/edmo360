# EDMO 360: Intelligent Campaign Studio

EDMO 360 is a web app that helps a university marketing team plan and launch campaigns for admissions events such as webinars, open houses and info sessions.

**[Live demo](https://edmo360.vercel.app)**

## Overview

Promoting an admissions event means choosing channels, splitting a budget, writing copy for each format and making sure no ad promises something the university cannot guarantee. EDMO 360 brings that work into one guided flow:

**Event brief → Channel plan → Draft creatives → Compliance checks → Human approval → Launch**

- **Explainable plans.** Every recommended channel comes with a budget, an audience, an estimate and a reason.
- **Ready-to-edit drafts.** The app writes ads, an email, a landing page and a registration form for the event.
- **Built-in safeguards.** Copy that breaks a length limit or promises admission or a job cannot be approved.
- **People stay in control.** Nothing launches until a Marketing Manager has approved the plan and every asset.
- **Full history.** An activity log records who did what and when.

The project was built as an internship assignment for EDMO. Connected University, the institution in the demo, is fictional.

## Demo accounts

| Role | Email | Password | Access |
|---|---|---|---|
| Marketing Manager | `priya.nair@example.edu` | `Campaign#360` | Full campaign workflow |
| Admissions Advisor | `daniel.ortiz@example.edu` | `Campaign#360` | Upcoming events only, no access to campaigns |

The hosted API sleeps when idle, so the first sign-in can take a minute or so.

> **Launches are simulated.** Nothing is sent to an advertising platform. **Estimates are illustrative** planning values, not forecasts. All data is fictional.

## Screenshots

| Plan | Review |
|---|---|
| ![Channel plan](docs/screenshots/plan.png) | ![Compliance checks](docs/screenshots/creative.png) |
| ![Overview](docs/screenshots/overview.png) | ![Launch center](docs/screenshots/launch.png) |

## Running locally

The quickest way is Docker:

```bash
git clone https://github.com/Akshayvardhan/edmo360.git
cd edmo360
docker compose up --build
```

The app is then available at http://localhost:3000, with the same demo accounts.

<details>
<summary>Without Docker</summary>

Requires Java 17+, Maven 3.9, Node 22 and PostgreSQL 14+.

```bash
psql -U postgres -c "CREATE ROLE edmo360 LOGIN PASSWORD 'edmo360'" -c "CREATE DATABASE edmo360 OWNER edmo360"
cd backend && mvn spring-boot:run        # http://localhost:8080
cd frontend && npm ci && npm run dev     # second terminal, http://localhost:5173
```
</details>

## How it works

1. **Brief.** A three-step form with validation in the browser and on the server.
2. **Plan.** 4 to 6 recommended channels, each with an audience, an objective, a reason, an editable budget and an estimate. Totals update as budgets are edited. *Optimize allocation* shows a before and after comparison with a reason per channel, and changes nothing until it is applied.
3. **Plan approval.** Blocked if the plan is over budget or empty. Approval locks the plan and drafts the assets. Reopening it withdraws the approval.
4. **Creative.** One ad per channel, a landing page and a registration form. Each can be edited, regenerated, previewed and approved. Changing an approved asset withdraws its approval.
5. **Launch.** A readiness checklist, a preview of every asset, and a confirmation. The result lists what went live.
6. **Activity log.** Who did what and when, with filters. Refused approvals and launches are recorded too.

## Architecture

```mermaid
flowchart LR
  UI["React + TypeScript"] -->|"REST + JWT"| SEC["Spring Security<br/>role check on every request"]
  SEC --> API["Controllers and DTOs"]
  API --> SVC["Campaign, Plan, Asset,<br/>Launch services"]
  SVC --> ENG["planning<br/>recommend, analyze, optimize"]
  SVC --> CMP["compliance<br/>checks"]
  SVC --> GEN["TextGenerator"]
  GEN --> TPL["TemplateGenerator"]
  GEN -. optional .-> LLM["LlmGenerator"]
  SVC --> AUD["Audit log"]
  SVC --> DB[("PostgreSQL<br/>Flyway migrations")]
  AUD --> DB
```

`planning`, `compliance` and `generation` are plain Java with no Spring imports, so the rules can be read and tested on their own.

| Folder | Contents |
|---|---|
| `backend/.../planning` | Recommendation engine, plan analysis, budget optimizer |
| `backend/.../compliance` | Compliance checker |
| `backend/.../generation` | `TextGenerator` and its implementations |
| `backend/.../campaign` | Entities, workflow services, REST API |
| `backend/.../auth`, `config`, `audit` | Users and tokens, access rules, history |
| `frontend/src/pages`, `components`, `lib` | Screens, shared UI, API client and calculations |

**Stack:** React 19, TypeScript, Vite, Tailwind CSS, Recharts. Java 17, Spring Boot 3.5, Spring Security, Spring Data JPA. PostgreSQL and Flyway. JUnit 5, Mockito, Vitest and React Testing Library.

## Data model

```mermaid
erDiagram
  roles ||--o{ users : has
  users ||--o{ campaigns : creates
  campaigns ||--|| campaign_briefs : describes
  campaigns ||--o{ campaign_recommendations : plans
  campaigns ||--o{ campaign_assets : contains
  campaign_assets ||--o| registration_forms : "is form"
  registration_forms ||--o{ registration_form_fields : has
  campaign_assets ||--o{ landing_page_benefits : lists
  campaigns ||--o| campaign_launches : "launched as"
  campaign_launches ||--o{ campaign_launch_channels : records
  campaigns ||--o{ audit_logs : history
  users ||--o{ audit_logs : acts
```

A campaign moves through `PLANNING`, `IN_REVIEW` and `LAUNCHED`. Check results, readiness and health are calculated on every read and never stored, so they cannot go stale. `campaign_launches` is a snapshot of what went live. `university_events` holds the calendar.

## Recommendation algorithm

All numbers live in [`planning-assumptions.json`](backend/src/main/resources/planning-assumptions.json).

1. Keyword rules place the brief in a segment: professional, graduate or undergraduate.
2. The segment sets each channel's weight. LinkedIn has weight 0 for undergraduates.
3. Channels whose share is too small to run are dropped, keeping at least four.
4. The budget is split by weight. Rounding remainders go to the largest channel, so shares add up exactly.
5. `estimated registrations = budget / cost per registration`, rounded down. The cost is adjusted for event type and segment.

**Optimizer.** Every selected channel gets 5% of the budget. The rest fills the cheapest channel first, up to a ceiling per channel. Estimates are linear in budget, so this order is optimal within the ceilings. The ceilings stand in for diminishing returns: an email list runs out. Money that fits nowhere is reported as unallocated.

**About the costs.** Meta is set at $10 per registration, in line with a [vendor-reported $8 to $12 for webinars](https://www.growthspreeofficial.com/blogs/meta-ads-webinar-promotion-b2b-saas-2026). Search ($22) and LinkedIn ($38) are deliberately lower than published education *lead* costs of about [$77](https://www.webtonic.io/blog/education-coaching-digital-marketing-statistics) and [$64](https://www.webtonic.io/blog/education-coaching-linkedin-ads-statistics), on the assumption that signing up for a free event is a smaller step than an inquiry. A real deployment would replace these with the university's own campaign results.

## Compliance rules

| Check | Blocks approval |
|---|---|
| Copy exceeds the channel limit (Google headline 30, description 90) | Yes |
| Headline, text, description or call to action is empty (form notes are optional) | Yes |
| Text promises admission | Yes |
| Text guarantees a job, salary, scholarship, visa or other outcome | Yes |
| Form has no required email-consent checkbox | Yes |
| Form has no required email field, a duplicate field or an empty label | Yes |
| Absolute wording such as "best university" | No, warning |

Limits and patterns live in one file, [`compliance-rules.json`](backend/src/main/resources/compliance-rules.json). The API serves it to the browser for live feedback, while the server decides at approval and again at launch. Both checkers are tested against the same [example sentences](backend/src/test/resources/compliance-cases.json), including disguised ones ("Guaranteed-admission") and honest ones that must pass ("Attending does not guarantee admission").

## Text generation

`TextGenerator` has two implementations. `TemplateGenerator` works offline with three angles per format. `LlmGenerator` calls any OpenAI-compatible endpoint when `LLM_API_KEY` is set. `FallbackTextGenerator` wraps them: if the provider fails, times out or returns copy that breaks a rule, templates are used. The key stays on the server, and a person still approves every draft.

## Security

- Passwords are stored as BCrypt hashes. Tokens are signed with HS256 and last 8 hours.
- Everything under `/api` requires the Marketing Manager role unless it is listed as open, so a new endpoint is private by default. An Admissions Advisor gets `403`.
- The token carries identity only. The role is read from the database on each request, so a deactivated user is out immediately.
- Approvals name the revision that was reviewed. If a colleague changed the text meanwhile, the server answers `409`.
- Database triggers reject any update, delete or truncate on the audit log.

## API

| Method and path | Purpose | Access |
|---|---|---|
| `POST /api/auth/login` | Sign in | Public |
| `GET /api/auth/me`, `GET /api/events` | Profile, event calendar | Any user |
| `GET /api/dashboard`, `GET /api/reference` | Overview, rules and assumptions | Manager |
| `GET, POST /api/campaigns`, `GET /api/campaigns/{id}` | List, create, read | Manager |
| `PUT /api/campaigns/{id}/brief` | Change the brief | Manager |
| `POST /api/campaigns/{id}/recommendations` | Generate again | Manager |
| `PUT /api/campaigns/{id}/plan` | Budgets and selection | Manager |
| `GET, POST /api/campaigns/{id}/plan/optimization` | Preview, apply | Manager |
| `POST /api/campaigns/{id}/plan/approval`, `.../reopening` | Approve, reopen | Manager |
| `PUT /api/campaigns/{id}/assets/{assetId}` | Edit | Manager |
| `POST .../assets/{assetId}/regeneration`, `.../approval` | Regenerate, approve | Manager |
| `POST /api/campaigns/{id}/launch` | Simulated launch | Manager |
| `GET /api/audit` | History with filters | Manager |

A closed gate answers `422` with a list of reasons.

## Tests

```bash
cd backend && mvn test      # starts its own PostgreSQL, no Docker needed
cd frontend && npm test
```

Backend tests cover the calculations, every compliance rule, the generators, role access, approval gates, launch and the audit log, through the real HTTP and security layers. The same commands run in GitHub Actions on each push.

## Environment variables

| Variable | Default | Purpose |
|---|---|---|
| `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD` | local values | Database connection |
| `DB_PARAMS` | empty | For example `?sslmode=require` |
| `JWT_SECRET` | random per start | Signing key, 32+ characters. Required for a stable production setup |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | Address of the frontend |
| `LLM_API_KEY`, `LLM_BASE_URL`, `LLM_MODEL` | empty, OpenAI, `gpt-4o-mini` | Optional language model |
| `SEED_DEMO_DATA`, `DEMO_PASSWORD` | `true`, `Campaign#360` | Sample data and accounts |
| `VITE_API_BASE_URL` | empty | Backend address, set when the frontend is built |
| `VITE_SHOW_DEMO_LOGIN` | `true` | Demo accounts on the sign-in page |

## Deployment

The frontend is hosted on Vercel, and the API and PostgreSQL database on Render.

- **Render:** [`render.yaml`](render.yaml) is a Blueprint that creates the API and the database. `CORS_ALLOWED_ORIGINS` holds the Vercel address.
- **Vercel:** the root directory is `frontend`, and `VITE_API_BASE_URL` holds the Render address.

## Key decisions

- **Rules, not AI, decide the plan.** A budget has to be explainable and repeatable. AI only writes drafts.
- **One response shape.** Every campaign action returns the full campaign, so the interface never guesses new state.
- **Failing copy can be saved but not approved.** People need to save unfinished work.
- **No "approve all" button.** Each asset is reviewed on its own.
- **Falling short of the goal warns, going over budget blocks.** The first is a judgment call, the second is not.

## Known limitations

- Pattern matching catches common promises, not every possible phrasing. Human approval is the second line.
- Email, retargeting and organic limits are sensible house rules, not platform rules.
- The token sits in browser storage. An `HttpOnly` cookie would be safer against script injection.
- Sign-in has no rate limit or password reset. Copy and dates are US English and Eastern Time.
- The campaign list and dashboard load every campaign, which suits dozens, not thousands.

## Future improvements

Planned next steps are a chat panel that runs the same flow from plain language with a confirm button before each approval, separate creator and approver roles, actual results next to estimates, and assumptions that can be edited in the app.

## Use of AI tools

I built this project with Claude (Anthropic) as a coding assistant, and Claude wrote most of the code, tests and documentation.

- **Direction.** I supplied the assignment and a detailed product and technical specification for Claude to build from.
- **Checking the result.** I ran the app, hit a sign-in failure in the Docker setup, and had it traced to a proxy header and fixed. I then had the project audited against the assignment brief.
- **Improvements from that audit.** Probing the claims checker with new phrasings showed that some promises, such as "Every graduate lands a job", could get through. The rules were extended, and 18 example sentences were added to the shared tests. Landing page regeneration was also improved.
- **Release.** I set up the Render and Vercel deployments. The full flow, from brief to launch, was then tested on the live site with an AI-run browser script.

The app itself does not depend on AI. Templates write the drafts by default, a language model is optional, and a person approves every asset.
