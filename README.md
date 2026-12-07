# TapBook — Appointment Booking Platform with AI Agents

**Hackathon 2026 · Business & Productivity track**

TapBook connects customers with appointment-based businesses (dental clinics, salons,
hotels) and gives business owners a management dashboard with AI-powered assistants —
an in-app agent that *performs actions* for users, not just chat.

## Quick start (no Maven install needed)
```bash
mvnw.cmd spring-boot:run     # Windows
./mvnw spring-boot:run       # Mac/Linux
```
Open http://localhost:8080 — first run downloads dependencies (a few minutes).

**Demo logins** (password `password123` for all):
| Role | Email |
|---|---|
| Customer | `ali@example.com` |
| Dental clinic owner | `aina@dental.com` |
| Salon owner | `nadia@salon.com` |
| Staff — dentist | `hana@dental.com` |
| Staff — senior stylist | `kavitha@salon.com` |

New to the team? Read **SETUP.md** for full onboarding. Project plan & decisions: **NOTES.md**.

## Feature overview

### Customer
- Discover feed: reminder card for upcoming appointments + promotions from businesses you've visited
- Search with filters (name/location, category, budget range)
- Booking with a **slot calendar** — red = fully booked, yellow = one slot left, gray = closed days — then pick a free time slot
- Apply vouchers at booking; voucher wallet with claimed/redeemed history (codes in monospace)
- Favourite businesses; My Bookings calendar (green = upcoming, yellow = needs attention; blue = completed)
- Rate & review completed appointments
- AI **booking assistant** (🤖 chat): "book teeth cleaning tomorrow at 2pm" → the agent checks, books, cancels

### Business owner (manager)
- **My Business**: sales progress bar vs editable monthly target, summary cards, today's snapshot, notification feed (new bookings / cancellations / reviews, mark-as-read)
- **Smart Marketing Recommendations**: AI drafts ideas from booking history — approve (auto-publishes a promotion) or reject
- **Bookings**: month calendar with staff/service filters, AI staff assignment (considers role fit, workload, approved leave), unassigned-booking list, reschedule with customer notification, status tabs
- **Services**: catalogue with images; staff unavailability via mini range-picker calendar (manager-recorded leave is auto-approved)
- **Reviews**: customer ratings visible in the dashboard

### Staff
- Own schedule in a month calendar; clicked-day highlight
- Complete / No-show buttons — **only after the slot's end time** (enforced server-side)
- File an incident report on completed appointments
- Report unavailable days (whole day or custom hours) via range calendar — PENDING until manager approves

## Requirements coverage (graded)
- **Java backend** — Spring Boot 3, Java 21 target; frontend language free (HTML/CSS/JS)
- **Inheritance** — `User` → `Customer` / `BusinessOwner` / `StaffAccount`; `Service` → `DentalService` / `SalonService` / `HotelService`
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

## Tech
- **Backend**: Java 21, Spring Boot 3.3 (Web, Data JPA, Validation), H2 file database
- **Frontend**: single-page vanilla HTML/CSS/JS served by Spring Boot — no build pipeline
- **Fonts**: Plus Jakarta Sans (body), Poppins (headings/promos), JetBrains Mono (voucher codes)
- **AI**: ilmu-glm-5.3 via OpenAI-compatible chat/completions API
- **Build**: Maven Wrapper (`mvnw`) — teammates need only a JDK

## Security notes
- Passwords hashed (BCrypt) *(planned: see NOTES.md sprint list)*
- The LLM API key lives in `src/main/resources/application-local.yml` — **git-ignored, never commit it**
- `passwordHash` and card numbers are never returned in API responses
- Completion of appointments is validated server-side (cannot complete before the slot ends)
