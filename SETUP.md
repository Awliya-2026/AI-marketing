# TapBook Console — Setup Guide

## Requirements

- JDK 21 or newer (`java -version`)
- A terminal opened in the repository root
- No separately installed Maven is needed; the checked-in Maven Wrapper
  downloads Maven on first run

The root project is a standalone Java console program. There is no browser,
Spring Boot server, AI key, database, or external runtime dependency.

## Build and launch

Windows PowerShell:

```powershell
.\mvnw.cmd clean package
java -jar target\booking-system-1.0.0.jar
```

macOS/Linux:

```sh
./mvnw clean package
java -jar target/booking-system-1.0.0.jar
```

Run the application from the directory where you want its `console-data`
folder created; normally that is the repository root. The program writes
records after each menu action and loads them the next time it starts.

## First use

1. Select **Register business owner**, enter your account details and business
   name, then log in.
2. Use **Add service** to create a Dental, Salon, or Hotel service.
3. Use **Manage staff → Add staff account** to create staff login credentials.
4. Register a customer, search services, and create a future booking.
5. Staff and owners can manage the booking; completion/no-show is rejected
   until the service duration has elapsed.

All prompts are line-based text input. Booking times use
`YYYY-MM-DDTHH:MM` (for example `2027-04-15T14:30`); leave dates use
`YYYY-MM-DD`.

## Persistent files

See README.md's **Persistence formats** table for every stored `.txt` format,
field order, statuses, and the generated report. Runtime data is written to
`console-data\`; keep it to preserve the app's records. It contains plain-text
passwords, so do not use real or reused passwords and do not share the folder.
Generated owner reports are written to `console-data\reports.txt`.

## Troubleshooting

- **`UnsupportedClassVersionError` or compiler release error:** install JDK 21
  or newer and confirm `java -version` and `javac -version`.
- **Maven Wrapper cannot download Maven:** check network/proxy access to Maven
  Central, then rerun the wrapper command.
- **Records do not appear:** launch from the same working directory each time;
  the data path is relative to the process's current directory.
- **Could not load or save files:** check that `console-data\` is writable and
  that manually edited records still use the documented pipe-delimited format.
