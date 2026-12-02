# Appointment Booking System — Hackathon 2026 Notes

> Durable project memory. Read this file first in any new chat/session.

## Hackathon Facts
- **Hackathon:** Hackathon 2026 — track: **Business & Productivity**
- **Deadline:** upcoming Tuesday (confirm exact date/time with team!)
- **Team:** 4 members
- **Hard requirements:**
  - Backend must be **Java** (frontend language is free choice)
  - Must demonstrate **inheritance AND polymorphism** (graded)
  - Must have a **built-in AI agent feature** in the app (like YTL Bank's in-app AI assistant that performs actions for the user)
  - "Vibe coding" style project; tokens available for ilmu-glm-5.3

## Product Plan (from team lead, PDF plan)
- Mobile-friendly app for customers to book appointments + browse services
- Target users: general public + business owners (dental clinics, salons, hotels, etc.)

**Customer value:**
- Reduce double-booking issues
- Clearer service information
- Notifications for scheduled appointments
- Rate/review services

**Business owner value:**
- Personalised dashboard to manage bookings
- AI marketing agent to attract customers
- Cancellation policies to reduce no-shows / last-minute cancels

**System scope:**
1. User management: register, login, profile management
2. Appointment booking: online booking, scheduling calendar, cancellation
3. Business management: business profile, service details, pricing, customer records
4. Promotion management: AI assists promotion content + suggests publish time based on engagement/booking history

## UML Design (team's class diagram — reviewed)
Entities: abstract **User** (userId, fullName, email, passwordHash, phone, accountStatus)
- **Customer** extends User: browseBusiness, makeAppointment, cancelAppointment, viewBookingHistory, submitReview
- **BusinessOwner** extends User: manageBusinessProfile, manageServices, manageAppointments, managePromotions, viewAnalytics
- **Business** (businessId, name, description, address, contact, category, status, monthlySalesTarget) — owned 1..1 by BusinessOwner, provides 0..* Service
- **Service** (serviceId, name, description, price, duration, status)
- **BusinessSchedule** (dayOfWeek, openingTime, closingTime, isAvailable)
- **Appointment** (bookingDateTime, appointmentDate, startTime, endTime, status)
- **Promotion** + **PromotionDistribution** (deliveryStatus, viewedAt, clickedAt, redeemedAt)
- **MarketingRecommendation** (suggestedContent, reason, status) — AI-generated
- **Review** (rating, comment) and **Notification** (title, message, type, isRead)

### Review decisions (improvements agreed in chat)
1. **Polymorphism requirement** — inheritance exists (User hierarchy) but we add method overriding:
   - Make `Service` abstract with subclasses `DentalService`, `SalonService`, `HotelService`
   - Each overrides e.g. `calculateCancellationFee()` and `getSlotDuration()`
2. **AI agent design** — add `ChatSession` (chatId, user, createdAt, sendMessage) and
   `AgentAction` (actionId, chatId, actionType, parametersJson, status) so the AI-agent
   story is visible in the design: user chats → LLM decides → AgentAction executed (check
   availability / create booking / cancel) via tool-calling.
3. **Appointment must reference the Service booked** (missing link in diagram)
4. **Payment** entity (paymentId, appointmentId, amount, method, status) — optional, add if time permits
5. Never expose `passwordHash` in API responses

## Tech Stack & Architecture
- **Backend:** Java 21 target (runs on installed JDK 27), Spring Boot 3.x, Maven
  - Build via **Maven Wrapper (`mvnw.cmd`)** — teammates do NOT need Maven installed; `mvn` also works if present
- **Frontend:** free choice — plan: simple HTML/JS (or React) talking to REST API
- **Database:** start with H2 (file-based, zero setup) so the demo works on any laptop; can switch to MySQL later if time
- **AI agent:** backend exposes booking "tools" (checkAvailability, createBooking, cancelBooking, suggestPromotion) that the LLM calls based on chat messages. Endpoint e.g. POST /api/chat {message} → agent loop → actions + reply.

## Repository & Collaboration
- Local folder: `C:\Users\nawli\booking-system` (git repo)
- GitHub: team creates one private repo → add 3 collaborators → everyone clones
- Daily flow: `git pull` → work → `git add` → `git commit -m "..."` → `git push`
- Avoid merge conflicts: teammate 1 = frontend, teammates 2-3 = Java backend, teammate 4 = AI integration (different folders)
- NOTE on this machine: `git` is not on PATH — use full path `C:\Program Files\Git\cmd\git.exe` until fixed

## Build & Run (after scaffold)
```
mvnw.cmd spring-boot:run     (Windows)
./mvnw spring-boot:run       (Mac/Linux teammates)
```
App at http://localhost:8080

## Sprint Checklist
- [ ] Project skeleton + entities + inheritance/polymorphism demo
- [ ] Auth: register/login (basic)
- [ ] Booking flow: browse business → pick service → create appointment (double-booking guard!)
- [ ] AI chat endpoint with tool-calling agent
- [ ] Business owner dashboard (list/manage appointments)
- [ ] Frontend pages
- [ ] README + demo video + submit before Tuesday
