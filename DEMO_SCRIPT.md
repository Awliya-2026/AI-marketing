# TapBook Console Demo

Build and run from the repository root with `.\mvnw.cmd clean package` and
`java -jar target\booking-system-1.0.0.jar`.

1. Register a business owner and add a Dental or Salon service.
2. Add a staff account and create an active promotion.
3. Exit, register a customer, search for the new service, and book a future
   slot using the promotion code.
4. Log in as the owner, assign the booking, reschedule it, then create another
   booking to show overlap protection.
5. Log in as staff and submit a leave request. Log back in as the owner to
   approve it.
6. Generate the business report and show `console-data\reports.txt`.
7. Restart the program to demonstrate that accounts, bookings, and promotions
   reload from the documented `.txt` files.

To demonstrate the completion guard, try to mark a future booking completed;
the console refuses until its scheduled service duration has elapsed.
`README.md` documents the complete menu workflows, assignment topics, and
persistent file formats.
