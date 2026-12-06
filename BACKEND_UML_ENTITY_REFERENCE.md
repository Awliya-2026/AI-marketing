# TapBook Console Class Reference

The root Maven application is a standalone Java console app. Its production
classes are in
`src/main/java/com/hackathon/bookingsystem/console/`; there are no Spring,
JPA, web-controller, database, or API classes.

## Inheritance and polymorphism

- Abstract `User` defines `id`, `name`, `email`, `password`, and `roleName()`.
  `Customer`, `BusinessOwner`, and `Staff` provide role-specific identity.
- Abstract `Service` contains business, category, price, and duration.
  `DentalService`, `SalonService`, and `HotelService` override `typeName()` and
  `cancellationFee(start, now)`. `Customer` cancellation dispatches through the
  actual service subtype.

## Array-backed records

`DataStore` owns a separate fixed array and counter for each record type:
`Customer[]`, `BusinessOwner[]`, `Staff[]`, `Service[]`, `Booking[]`,
`Review[]`, `Promotion[]`, and `LeaveRequest[]`. All lookup, insertion,
availability, and removal logic is done using loops; no collections, maps,
sets, or streams hold application records.

`FileRepository` reloads/saves each record array to its matching file under
`console-data\`. `ReportService` writes business reports to
`console-data\reports.txt`. Field order and statuses are defined in README.md.

## Class responsibilities

| Class | Responsibility |
|---|---|
| `ConsoleApplication` | Scanner-driven registration, login, and role menus |
| `DataStore` | Fixed record arrays, counters, search, add, delete, and slot checks |
| `FileRepository` | Plain-text load/save |
| `ReportService` | Business report generation |
| `Booking` | Customer, service, staff, start time, status, promotion, total |
| `Promotion` | Business code, percentage, active flag |
| `Review` | Booking rating and comment |
| `LeaveRequest` | Staff date/reason and approval status |
| `BookingException`, `SlotNotFinishedException` | Booking policy and timing errors |
