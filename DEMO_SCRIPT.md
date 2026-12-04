# Demo Script — TapBook (record with screen capture)

Total length target: **3–4 minutes**. Start the app first (`mvnw.cmd spring-boot:run`),
wait until http://localhost:8080 loads, THEN start recording.

Tip: use the pre-seeded data. Speak slowly; every click should land before you talk about it.

---

## 0. Intro (15s)
> "Meet **TapBook** — a booking platform for appointment-based businesses like dental
> clinics and salons, built for the Business & Productivity track. Customers book in
> seconds; owners get an AI-powered management dashboard. Let me show you both sides."

## 1. Customer: discover & book (45s)
Login as `ali@example.com` / `password123`.

1. **Home feed** — point at the reminder card ("upcoming appointments") and the
   "For you" promotions ("these come from businesses Ali has actually visited").
2. **Search filters** — type "shah", show only Glow Salon remains. Then clear, pick
   category filter to show narrowing.
3. **Browse** — businesses with photos, favourite stars. Click ☆ on one.
4. **Book** — View services → pick "Signature Haircut" → Book.
   **This is the slot calendar**: "red is fully booked, yellow has one slot left,
   gray means closed. I click a day…" → pick a free slot → optionally attach a voucher
   from the dropdown → Confirm. "Booked, with a confirmation number."

## 2. The AI agent (45s) — the centerpiece
Open the 🤖 chat.
1. Type: **"book teeth cleaning on the 15th at 2pm"**
   → agent replies "Done! Booked…" with a confirmation number.
2. Say: "show my bookings" / ask "what can you do?"
3. Go to **Calendar (My Bookings)** — the new booking is there, and the calendar
   shows the day in green.
> "That's a real AI agent, not a canned chatbot — the LLM decides an action and our
> Java backend executes it against the booking system. Every decision is logged for audit."

## 3. Vouchers & reviews (30s)
1. **Vouchers tab** — claim a promotion, show the code (monospace), show redeemed history.
2. **Calendar** — find a completed appointment → **⭐ Rate** → give 5 stars with a comment.
> "The review goes straight into the owner's notification feed — you'll see it in a second."

## 4. Owner: management dashboard (60s)
Logout → login as `aina@dental.com` / `password123`.

1. **My Business** — sales bar vs target ("94% of the monthly goal"), summary cards,
   **Notifications above appointments** — point at the review that just arrived!
   Mark all read. Show the AI recommendation card → **Approve** → it becomes a real promotion.
2. **Bookings** — calendar with filters; click a busy day; show **🤖 AI assign** on an
   unassigned booking ("the AI picks staff by role fit, workload and approved leave").
   Show the leave mini range-picker calendar (select two days — amaranth endpoints).
3. **Services** — catalogue with images, add a service with a category dropdown
   ("the category creates a different Java subclass — that's our polymorphism requirement").
4. **Staff side** — logout, login `hana@dental.com`:
   - month calendar of own schedule, click a day (highlight), **Complete** only appears
     after the slot ends — "enforced server-side, you can't fake it"
   - report unavailable days with the range calendar (whole day or custom hours)

## 5. Closing (15s)
> "Both target users are fully served: customers get instant, transparent booking;
> owners get analytics, marketing AI, and staff coordination. Built in Java with
> Spring Boot, with inheritance and polymorphism across user and service types —
> and AI agents doing real work, not just talking. **TapBook — book, managed, done.**"

---

## Backup answers for Q&A
- **Why no React?** Zero build pipeline for a 4-day sprint; anyone can edit; complexity budget went to backend + AI.
- **Where's the AI key?** In a git-ignored local config — never committed (show `git check-ignore`).
- **Can you complete an appointment early?** No — rejected server-side (demo: click Complete before slot end).
- **Reviews/distribution analytics** — designed in UML (Review/PromotionDistribution classes); review *notifications* shipped; full tracking post-hackathon.

## Pre-flight checklist (before recording)
- [ ] App running, logged out, on the home page
- [ ] Browser zoom 100%, bookmarks bar hidden
- [ ] Slot calendar shows this month with some red/green days (book a few test slots if needed)
- [ ] One unassigned booking exists for the AI-assign demo
- [ ] One completed appointment exists for the review demo
- [ ] Microphone tested
