# TapBook — Appointment Booking Platform with AI Agents

**Hackathon 2026 · Business & Productivity track**

TapBook connects customers with appointment-based businesses (dental clinics, salons,
hotels) and gives business owners a management dashboard with AI-powered assistants —
an in-app agent that *performs actions* for users, not just chat.

## Quick start (no Maven install needed)

Requirements: **Java 21+ (JDK)** installed. No Maven needed — the wrapper is included.
No Java yet? Install it from https://adoptium.net (Temurin 21, default options), then verify with `java -version` in a new terminal.

```bash
mvnw.cmd spring-boot:run     # Windows
./mvnw spring-boot:run       # Mac/Linux
```
Open http://localhost:8080 — the first run downloads dependencies (a few minutes), seeds the demo data and creates the 13 data .txt files in `data/`.

**Fresh demo state:** stop the app, delete the `data/` folder, run again — mock data reseeds and all text files are regenerated.

**AI note:** the AI chat/assistant features need an API key in `src/main/resources/application-local.yml` (a template is provided). Everything else works without it.

**Demo logins** (password `password123` for all):

| Role | Email |
|---|---|
| Customer | `ali@example.com` |
| Dental clinic owner | `aina@dental.com` |
| Salon owner | `nadia@salon.com` |
| Staff — dentist | `hana@dental.com` |
| Staff — senior stylist | `kavitha@salon.com` |

New to the team? Read **SETUP.md** for full onboarding. Project plan & decisions: **NOTES.md**.

📄 **Project report:** REPORT-G08_T5.pdf (in this repository)

## Feature overview

### Customer
- Discover feed: reminder card for upcoming appointments + promotions from businesses you've visited
- Search with filters (name/location, category, budget range)
- Booking with a **slot calendar** — red = fully booked, yellow = one slot left, gray = closed days — then pick a free time slot
- Apply vouchers **or enter promotion codes** at booking; claim voucher-backed promotions from the Vouchers page (hidden once you claimed them); wallet with claimed/redeemed history
- Favourite businesses; My Bookings calendar (green = upcoming, yellow = needs attention; blue = completed)
- Rate & review completed appointments
- AI **booking assistant** (🤖 chat): "book teeth cleaning tomorrow at 2pm" → the agent checks, books, cancels

### Business owner (manager)
- **My Business**: sales progress bar vs editable monthly target, summary cards, today's snapshot, notification feed (new bookings / cancellations / reviews, mark-as-read)
- **Smart Marketing Recommendations**: AI drafts ideas from booking history — review, edit and publish as a Promotion or a claimable Voucher, or reject
- **Bookings**: month calendar with staff/service filters, AI staff assignment (considers role fit, workload, approved leave), unassigned-booking list, reschedule with customer notification, status tabs
- **Services**: catalogue with images; AI Service Generator drafts a service with its slot schedule; structured business schedule (operating days, daily hours, half-days) drives slot generation; staff unavailability via mini range-picker calendar
- **Reviews**: customer ratings visible in the dashboard

### Staff
- Own schedule in a month calendar; clicked-day highlight
- Complete / No-show buttons — **only after the slot's end time** (enforced server-side)
- File an incident report on completed appointments
- Report unavailable days (whole day or custom hours) via range calendar — PENDING until manager approves; withdraw pending requests
- **AI schedule assistant** (🤖 chat): "who are my customers on 2026-12-15?" — real day schedule, not bookings
- Self-registration: pick your business + position, account is PENDING until the owner approves it from the dashboard notifications

## Data files (graded)
The `data/` folder holds 13 plain-text files — one per record type: customers, owners, staff, businesses, services, bookings, promotions, vouchers, reviews, leaves, favourites, notifications and stats (one comma-separated record per line).
- Every change (new booking, cancellation, registration…) re-exports the files immediately
- On startup the program reloads them into memory (plain arrays with counters — no Java Collections in the file-I/O classes), demonstrating the graded data-persistence requirement
- `stats.txt` (date, bookingsThatDay) is written by `BookingStatsStore`; the other 12 by `TxtFileService`
- The H2 file database (`data/bookingdb.mv.db`) sits alongside them and persists records between runs
- The AI API key lives in `application-local.yml` (git-ignored). Delete the `data/` folder for a fresh demo database — mock data reseeds on the next run
## Requirements coverage (graded)
- **Java backend** — Spring Boot 3, Java 21 target; frontend language free (HTML/CSS/JS)
- **Inheritance** — `User` → `Customer` / `BusinessOwner` / `StaffAccount`; `Service` → `StrictService` / `LenientService` / `StrictestService`
- **Polymorphism** — `calculateCancellationFee()` and `getSlotDurationMinutes()` behave differently per service subclass (hotels: full price within 48h; dental: 50% within 24h; salon: flat RM10 same-day); `getDashboardSummary()` per user type
- **Built-in AI agent** — LLM (ilmu-glm-5.3) with tool-calling: the model decides an action (`CREATE_BOOKING`, `CANCEL_BOOKING`, `CHECK_AVAILABILITY`, `REPLY`), the backend executes it, every decision is logged (`AgentAction` table)

## API summary
| Method | Path | Purpose |
|---|---|---|
| POST | /api/users/register, /login | account management (specific error messages) |
| GET/PUT | /api/users/{id} | profile incl. card, marketing preference |
| GET | /api/customer/search | discover + filters |
| GET | /api/customer/reminders, /feed | home feed |
| POST | /api/customer/vouchers/claim, /by-code | voucher wallet |
| POST | /api/customer/reviews | rate completed appointments |
| GET | /api/slots/calendar, /slots/day | booking slot availability |
| POST | /api/chat | AI agent (tool-calling) |
| GET/PUT | /api/owner/business, /services, /bookings | manager: profile, services, bookings |
| PUT | /api/owner/bookings/{id}/assign, /reschedule | staff assignment, reschedule |
| POST | /api/owner/ai-assign/{id} | AI staff assignment |
| GET/POST | /api/owner/leave, /leave-detail | staff leave management |
| GET | /api/manager/analytics, /today, /notifications | dashboard |
| POST | /api/manager/recommendations (+/approve, /reject) | marketing recommendations |
| POST | /api/manager/promotions | manual promotion CRUD |
| PUT | /api/manager/password | change password |
| GET/POST | /api/staff/me, /availability, /schedule, /unavailable | staff portal |
| GET | /api/staff/day/{userId}?date= | staff day view (customers + slots) |
| PUT | /api/staff/approve/{staffId} | approve pending staff registration |
| GET | /api/owner/staff-available | assignable staff for a date (excludes approved leave) |
| POST | /api/customer/vouchers/apply-code | apply a promotion code at booking |
| GET | /api/owner/public-promotions | claimable promotions (per customer) |

## Tech
- **Backend**: Java 21, Spring Boot 3.3 (Web, Data JPA, Validation), H2 file database
- **Frontend**: single-page vanilla HTML/CSS/JS served by Spring Boot — no build pipeline
- **Fonts**: Plus Jakarta Sans (body), Poppins (headings/promos), JetBrains Mono (voucher codes)
- **AI**: ilmu-glm-5.3 via OpenAI-compatible chat/completions API
- **Build**: Maven Wrapper (`mvnw`) — teammates need only a JDK

## Security notes
- Passwords stored as plain text for hackathon speed *(BCrypt planned — see NOTES.md)*
- The LLM API key lives in `src/main/resources/application-local.yml` — **git-ignored, never commit it**
- `passwordHash` and card numbers are never returned in API responses
- Completion of appointments is validated server-side (cannot complete before the slot ends)
