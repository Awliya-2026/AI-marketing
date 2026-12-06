# TapBook — Java Console Booking Application

TapBook is a standalone Java 21 appointment-booking console application. Every
interaction is through text menus read with `Scanner`. Application domain data
is held only in fixed Java arrays (each array has its own record counter), saved
to plain-text files, and reloaded on startup. It uses no Spring, database, web
server, or third-party runtime library.

## Run

Install JDK 21 or newer and run from the repository root:

```powershell
.\mvnw.cmd clean package
java -jar target\booking-system-1.0.0.jar
```

Or compile and run without packaging:

```powershell
.\mvnw.cmd compile
java -cp target\classes com.hackathon.bookingsystem.console.ConsoleApplication
```

On macOS/Linux, use `./mvnw clean package` and `java -jar
target/booking-system-1.0.0.jar`. Maven Wrapper downloads Maven on first use.
The application creates `console-data\` in its current working directory.
Keep that directory to retain accounts and bookings between runs.

Register a customer and a business owner through the startup menu. An owner
adds services and creates staff accounts; staff then sign in using credentials
provided by their owner.

## Role menus

- **Customer:** search services by business/name/category, book future slots,
  apply active business promotion codes, view/cancel own bookings, and review
  completed bookings. Overlapping appointments at a business are rejected.
- **Business owner / manager:** add/list/delete services, manage staff and
  availability, view/assign/reschedule/cancel bookings, mark completed or
  no-show, publish promotions, approve/reject staff leave, view reviews, and
  generate a report. A service with booking history cannot be deleted.
- **Staff:** view assigned schedule, set availability, request/view leave, and
  mark an assigned booking completed or no-show only after its full slot ends.

Cancellation fees are polymorphic: dental charges 50% within 24 hours, salon
charges up to RM10 for same-day cancellation, and hotel charges the full price
within 48 hours. Promotions apply a percentage discount at booking.

## Assignment concepts (weeks 1–10)

The console demonstrates Java fundamentals (week 1), selection and repetition
(weeks 2–3), fixed arrays and array counters (week 4), methods (week 5), file
input/output and classes (weeks 6–7), `User` inheritance (week 8), overridden
`Service` cancellation behavior (week 9), and exception handling (week 10).
`Customer`, `BusinessOwner`, and `Staff` inherit `User`; `DentalService`,
`SalonService`, and `HotelService` inherit `Service`.

There are more than ten Java classes under
`src/main/java/com/hackathon/bookingsystem/console/`. Searches, additions, and
service deletion use explicit loops. Domain records are kept in separate
`Customer[]`, `BusinessOwner[]`, `Staff[]`, `Service[]`, `Booking[]`,
`Review[]`, `Promotion[]`, and `LeaveRequest[]` arrays with a separate counter
for each. No Java collection, map, set, or stream is used for application
record storage.

## Persistence formats

Files are UTF-8/plain-text, one record per line, with `|` between fields and no
header. Text input containing `|` or line breaks is sanitized before saving.
IDs are integers; dates/times use ISO-8601; money and percentages are decimal
numbers. Files are created in `console-data\` as needed.

| File | Field order |
|---|---|
| `customers.txt` | `id|name|email|password` |
| `owners.txt` | `id|name|email|password|businessName` |
| `staff.txt` | `id|name|email|password|businessName|available` |
| `services.txt` | `id|type|businessName|name|category|price|durationMinutes`; type is `DENTAL`, `SALON`, or `HOTEL` |
| `bookings.txt` | `id|customerId|serviceId|staffId|startDateTime|status|promotionCode|total`; status is `CONFIRMED`, `CANCELLED`, `COMPLETED`, or `NO_SHOW`; staff ID `0` means unassigned; `-` means no promotion |
| `reviews.txt` | `id|bookingId|customerId|rating|comment` |
| `promotions.txt` | `id|businessName|code|percent|active` |
| `leaves.txt` | `id|staffId|date|reason|status`; status is `PENDING`, `APPROVED`, or `REJECTED` |

Owners can generate/overwrite `console-data\reports.txt`. It contains a
business booking/status/revenue summary and its reviews; it is output, not a
record input file.

**Demo limitation:** passwords are stored as plain text in local files for this
small course exercise. Do not use real or reused passwords; keep `console-data`
private. This is not a production authentication system.
