# Appointment Booking System — Hackathon 2026

Business & Productivity track. A booking platform for appointment-based businesses
(dental clinics, salons, hotels) with a built-in AI agent that books on your behalf.

## Team & task split
| Member | Area |
|---|---|
| 1 | Frontend |
| 2-3 | Java backend |
| 4 | AI agent integration |

## Quick start (no Maven installation needed)
```bash
mvnw.cmd spring-boot:run     # Windows
./mvnw spring-boot:run       # Mac/Linux
```
Open http://localhost:8080 — demo login: `ali@example.com` / `password123`
H2 database console: http://localhost:8080/h2-console (JDBC URL `jdbc:h2:file:./data/bookingdb`, user `sa`, empty password)

## Requirements coverage
- **Java backend** — Spring Boot 3, Java 21 target
- **Inheritance** — abstract `User` → `Customer` / `BusinessOwner`; abstract `Service` → `DentalService` / `SalonService` / `HotelService`
- **Polymorphism** — `calculateCancellationFee()` and `getSlotDurationMinutes()` behave differently per subclass; see `BookingService.cancelBooking()`
- **AI agent** — `POST /api/chat` → LLM decides an action (check availability / create booking / cancel) → backend executes it; every decision is stored as `AgentAction`

## API summary
| Method | Path | Purpose |
|---|---|---|
| POST | /api/users/register | register (role: CUSTOMER or OWNER) |
| POST | /api/users/login | login |
| GET | /api/users/businesses | browse businesses |
| POST | /api/services | add a service (category picks the subclass) |
| POST | /api/bookings | create appointment (409 if slot taken) |
| DELETE | /api/bookings/{id} | cancel — returns polymorphic cancellation fee |
| GET | /api/bookings/customer/{id} | my bookings |
| GET | /api/bookings/business/{id} | owner dashboard bookings |
| POST | /api/chat | AI agent endpoint |

## AI token
Put the hackathon-provided LLM token in `src/main/resources/application.yml` under `app.ai.api-key`
(or better: `application-local.yml`, which is git-ignored).
