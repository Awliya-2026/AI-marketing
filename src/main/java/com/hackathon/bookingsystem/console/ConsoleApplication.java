package com.hackathon.bookingsystem.console;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Scanner;

/**
 * Text-menu entry point for TapBook. Menus dispatch to role-specific workflows
 * and save the in-memory array records after every interaction.
 */
public final class ConsoleApplication {
    private final Scanner scanner = new Scanner(System.in);
    private final DataStore data = new DataStore();
    private final FileRepository repository = new FileRepository();
    private final ReportService reports = new ReportService();
    private boolean running = true;

    /** Starts the line-oriented console application. */
    public static void main(String[] args) {
        new ConsoleApplication().run();
    }

    /** Loads persisted records, dispatches menus, and saves changes before exit. */
    private void run() {
        try {
            repository.load(data);
            System.out.println("TapBook console ready. Loaded " + data.customerCount + " customers, "
                    + data.ownerCount + " owners, and " + data.bookingCount + " bookings.");
            while (running) {
                System.out.println("\n=== TapBook ===");
                System.out.println("1. Register customer  2. Register business owner  3. Log in  0. Exit");
                int choice = readInt("Choose: ");
                if (!running || choice == 0) break;
                try {
                    switch (choice) {
                        case 1 -> registerCustomer();
                        case 2 -> registerOwner();
                        case 3 -> login();
                        default -> System.out.println("Choose one of the listed options.");
                    }
                } catch (IllegalArgumentException | IllegalStateException exception) {
                    System.out.println("Could not complete that action: " + exception.getMessage());
                }
                saveRecords();
            }
            saveRecords();
            System.out.println("Goodbye.");
        } catch (IOException exception) {
            System.err.println("Could not load or save console-data files: " + exception.getMessage());
        }
    }

    /** Creates a customer account after validating a unique email address. */
    private void registerCustomer() {
        String name = required("Your name: ");
        String email = required("Email: ");
        String password = required("Password: ");
        if (data.emailExists(email)) {
            System.out.println("That email already has an account.");
            return;
        }
        data.add(new Customer(data.nextCustomerId(), DataStore.clean(name),
                DataStore.clean(email).toLowerCase(), DataStore.clean(password)));
        System.out.println("Customer account created. Log in to browse and book.");
    }

    /** Creates a manager account and associates it with the supplied business name. */
    private void registerOwner() {
        String name = required("Your name: ");
        String email = required("Email: ");
        String password = required("Password: ");
        String business = required("Business name: ");
        if (data.emailExists(email)) {
            System.out.println("That email already has an account.");
            return;
        }
        if (data.businessExists(business)) {
            System.out.println("That business already has an owner account.");
            return;
        }
        data.add(new BusinessOwner(data.nextOwnerId(), DataStore.clean(name),
                DataStore.clean(email).toLowerCase(), DataStore.clean(password), DataStore.clean(business)));
        System.out.println("Owner account created for " + business + ". Add services and staff in the owner menu.");
    }

    /** Authenticates an account and opens the menu for its role. */
    private void login() {
        String email = required("Email: ");
        String password = required("Password: ");
        Customer customer = data.loginCustomer(email, password);
        if (customer != null) {
            System.out.println("Welcome, " + customer.name + " (" + customer.roleName() + ").");
            customerMenu(customer);
            return;
        }
        BusinessOwner owner = data.loginOwner(email, password);
        if (owner != null) {
            System.out.println("Welcome, " + owner.name + " (" + owner.roleName() + ").");
            ownerMenu(owner);
            return;
        }
        Staff member = data.loginStaff(email, password);
        if (member != null) {
            System.out.println("Welcome, " + member.name + " (" + member.roleName() + ").");
            staffMenu(member);
            return;
        }
        System.out.println("Email or password was not recognized.");
    }

    /** Provides booking, cancellation, review, and promotion actions to customers. */
    private void customerMenu(Customer customer) {
        while (running) {
            System.out.println("\n--- Customer menu ---");
            System.out.println("1. Browse/search services  2. Book  3. My bookings  4. Cancel booking");
            System.out.println("5. Review completed booking  6. Browse promotions  0. Log out");
            int choice = readInt("Choose: ");
            if (!running || choice == 0) break;
            try {
                switch (choice) {
                    case 1 -> browseServices();
                    case 2 -> createBooking(customer);
                    case 3 -> showCustomerBookings(customer.id);
                    case 4 -> cancelCustomerBooking(customer);
                    case 5 -> addReview(customer);
                    case 6 -> showPromotions();
                    default -> System.out.println("Choose one of the listed options.");
                }
            } catch (BookingException | IllegalArgumentException | IllegalStateException exception) {
                System.out.println("Action not completed: " + exception.getMessage());
            }
            saveRecords();
        }
    }

    /** Searches the service array with a case-insensitive name, category, or business query. */
    private void browseServices() {
        String query = read("Search text (blank for all services): ").trim();
        int shown = 0;
        for (int i = 0; i < data.serviceCount; i++) {
            Service service = data.services[i];
            if (query.isEmpty() || containsIgnoreCase(service.name, query)
                    || containsIgnoreCase(service.category, query)
                    || containsIgnoreCase(service.businessName, query)) {
                showService(service);
                shown++;
            }
        }
        if (shown == 0) System.out.println("No matching services found.");
    }

    private void showService(Service service) {
        System.out.println("#" + service.id + " " + service.name + " [" + service.category + ", "
                + service.typeName() + "] — " + service.businessName + " — RM "
                + String.format("%.2f", service.price) + " / " + service.durationMinutes + " min");
    }

    /** Books a future service slot after checking business conflicts and promotion rules. */
    private void createBooking(Customer customer) throws BookingException {
        if (data.serviceCount == 0) {
            System.out.println("No services are listed yet.");
            return;
        }
        browseServices();
        int serviceId = readInt("Service ID: ");
        Service service = data.serviceById(serviceId);
        if (service == null) throw new BookingException("Service not found.");
        LocalDateTime start = readDateTime("Start time (YYYY-MM-DDTHH:MM): ");
        if (!start.isAfter(LocalDateTime.now())) throw new BookingException("Choose a future appointment time.");
        if (!data.isSlotOpen(service, start, service.durationMinutes)) {
            throw new BookingException("That time overlaps a booking for this business.");
        }
        String code = read("Promotion code (blank to skip): ").trim();
        double total = service.price;
        if (!code.isEmpty()) {
            Promotion promotion = data.activePromotion(code, service.businessName);
            if (promotion == null) throw new BookingException("That promotion is not active for this business.");
            total = service.price * (1 - promotion.percent / 100);
        } else {
            code = "-";
        }
        Booking booking = new Booking(data.nextBookingId(), customer.id, service.id, 0,
                start, "CONFIRMED", code, total);
        data.add(booking);
        System.out.println("Booking #" + booking.id + " confirmed for " + start + ". Total: RM "
                + String.format("%.2f", total));
    }

    private void showCustomerBookings(int customerId) {
        int shown = 0;
        for (int i = 0; i < data.bookingCount; i++) {
            Booking booking = data.bookings[i];
            if (booking.customerId == customerId) {
                showBooking(booking);
                shown++;
            }
        }
        if (shown == 0) System.out.println("You have no bookings.");
    }

    /** Cancels the customer's confirmed booking and applies its service-specific fee. */
    private void cancelCustomerBooking(Customer customer) throws BookingException {
        showCustomerBookings(customer.id);
        Booking booking = data.bookingById(readInt("Booking ID to cancel: "));
        if (booking == null || booking.customerId != customer.id) throw new BookingException("Booking not found.");
        if (!booking.status.equals("CONFIRMED")) throw new BookingException("Only confirmed bookings can be cancelled.");
        Service service = data.serviceById(booking.serviceId);
        LocalDateTime now = LocalDateTime.now();
        if (!booking.start.isAfter(now)) throw new BookingException("An appointment that has started cannot be cancelled.");
        double fee = service.cancellationFee(booking.start, now);
        System.out.println("Cancellation fee under the " + service.typeName() + " policy: RM "
                + String.format("%.2f", fee));
        if (yesNo("Confirm cancellation? (y/n): ")) {
            booking.status = "CANCELLED";
            System.out.println("Booking cancelled.");
        } else {
            System.out.println("Cancellation kept unchanged.");
        }
    }

    /** Accepts one rating only for a completed booking belonging to the customer. */
    private void addReview(Customer customer) throws BookingException {
        showCustomerBookings(customer.id);
        Booking booking = data.bookingById(readInt("Completed booking ID to review: "));
        if (booking == null || booking.customerId != customer.id || !booking.status.equals("COMPLETED")) {
            throw new BookingException("Only your completed bookings can be reviewed.");
        }
        if (data.hasReview(booking.id)) throw new BookingException("This booking already has a review.");
        int rating = readInt("Rating (1-5): ");
        if (rating < 1 || rating > 5) throw new BookingException("Rating must be from 1 to 5.");
        String comment = DataStore.clean(read("Comment: "));
        data.add(new Review(data.nextReviewId(), booking.id, customer.id, rating, comment));
        System.out.println("Thank you. Your review was saved.");
    }

    private void showPromotions() {
        boolean found = false;
        for (int i = 0; i < data.promotionCount; i++) {
            Promotion promotion = data.promotions[i];
            if (promotion.active) {
                System.out.println(promotion.code + " — " + promotion.businessName + " — "
                        + String.format("%.0f", promotion.percent) + "% off");
                found = true;
            }
        }
        if (!found) System.out.println("No active promotions.");
    }

    /** Provides business management and staff-approval actions to the owner. */
    private void ownerMenu(BusinessOwner owner) {
        while (running) {
            System.out.println("\n--- Owner / manager menu: " + owner.businessName + " ---");
            System.out.println("1. List services  2. Add service  3. Delete service  4. Manage staff");
            System.out.println("5. View bookings  6. Assign staff  7. Reschedule/change booking status");
            System.out.println("8. Manage promotions  9. Review/approve staff leave  10. Reviews");
            System.out.println("11. Generate business report  0. Log out");
            int choice = readInt("Choose: ");
            if (!running || choice == 0) break;
            try {
                switch (choice) {
                    case 1 -> showBusinessServices(owner.businessName);
                    case 2 -> addService(owner);
                    case 3 -> deleteService(owner);
                    case 4 -> manageStaff(owner);
                    case 5 -> showBusinessBookings(owner.businessName);
                    case 6 -> assignStaff(owner);
                    case 7 -> manageBooking(owner);
                    case 8 -> managePromotions(owner);
                    case 9 -> manageLeave(owner);
                    case 10 -> showBusinessReviews(owner.businessName);
                    case 11 -> writeReport(owner);
                    default -> System.out.println("Choose one of the listed options.");
                }
            } catch (BookingException | IllegalArgumentException | IllegalStateException exception) {
                System.out.println("Action not completed: " + exception.getMessage());
            }
            saveRecords();
        }
    }

    private void showBusinessServices(String businessName) {
        int count = 0;
        for (int i = 0; i < data.serviceCount; i++) {
            if (data.services[i].businessName.equalsIgnoreCase(businessName)) {
                showService(data.services[i]);
                count++;
            }
        }
        if (count == 0) System.out.println("No services have been added.");
    }

    private void addService(BusinessOwner owner) {
        System.out.println("Service type: 1. Dental  2. Salon  3. Hotel");
        int type = readInt("Choose type: ");
        String name = DataStore.clean(required("Service name: "));
        String category = DataStore.clean(required("Category: "));
        double price = readDouble("Price (RM): ");
        int duration = readInt("Duration in minutes: ");
        if (price <= 0 || duration <= 0) throw new IllegalArgumentException("Price and duration must be positive.");
        int id = data.nextServiceId();
        Service service;
        switch (type) {
            case 1 -> service = new DentalService(id, owner.businessName, name, category, price, duration);
            case 2 -> service = new SalonService(id, owner.businessName, name, category, price, duration);
            case 3 -> service = new HotelService(id, owner.businessName, name, category, price, duration);
            default -> throw new IllegalArgumentException("Select Dental, Salon, or Hotel.");
        }
        data.add(service);
        System.out.println(service.typeName() + " service added with ID " + service.id + ".");
    }

    private void deleteService(BusinessOwner owner) throws BookingException {
        showBusinessServices(owner.businessName);
        int id = readInt("Service ID to delete: ");
        Service service = data.serviceById(id);
        if (service == null || !service.businessName.equalsIgnoreCase(owner.businessName)) {
            throw new BookingException("That service does not belong to your business.");
        }
        for (int i = 0; i < data.bookingCount; i++) {
            if (data.bookings[i].serviceId == id) {
                throw new BookingException("A service with booking history cannot be deleted.");
            }
        }
        data.deleteService(id);
        System.out.println("Service deleted.");
    }

    private void manageStaff(BusinessOwner owner) {
        System.out.println("1. List staff  2. Add staff account  3. Toggle availability");
        int action = readInt("Choose: ");
        if (action == 1) {
            showBusinessStaff(owner.businessName);
        } else if (action == 2) {
            String name = DataStore.clean(required("Staff name: "));
            String email = required("Staff email: ").toLowerCase();
            String password = DataStore.clean(required("Temporary password: "));
            if (data.emailExists(email)) {
                System.out.println("That email already has an account.");
                return;
            }
            Staff member = new Staff(data.nextStaffId(), name, email, password, owner.businessName, true);
            data.add(member);
            System.out.println("Staff account created. Share the email and temporary password with the staff member.");
        } else if (action == 3) {
            showBusinessStaff(owner.businessName);
            Staff member = data.staffById(readInt("Staff ID: "));
            if (member == null || !member.businessName.equalsIgnoreCase(owner.businessName)) {
                System.out.println("Staff member not found.");
            } else {
                member.available = !member.available;
                System.out.println("Availability is now " + (member.available ? "available." : "unavailable."));
            }
        } else {
            System.out.println("Choose one of the listed options.");
        }
    }

    private void showBusinessStaff(String businessName) {
        int count = 0;
        for (int i = 0; i < data.staffCount; i++) {
            Staff member = data.staff[i];
            if (member.businessName.equalsIgnoreCase(businessName)) {
                System.out.println("#" + member.id + " " + member.name + " — " + member.email
                        + " — " + (member.available ? "available" : "unavailable"));
                count++;
            }
        }
        if (count == 0) System.out.println("No staff accounts have been added.");
    }

    private void showBusinessBookings(String businessName) {
        int count = 0;
        for (int i = 0; i < data.bookingCount; i++) {
            Booking booking = data.bookings[i];
            Service service = data.serviceById(booking.serviceId);
            if (service != null && service.businessName.equalsIgnoreCase(businessName)) {
                showBooking(booking);
                count++;
            }
        }
        if (count == 0) System.out.println("No bookings for this business.");
    }

    /** Assigns a confirmed booking to available staff without a leave or time conflict. */
    private void assignStaff(BusinessOwner owner) throws BookingException {
        showBusinessBookings(owner.businessName);
        Booking booking = data.bookingById(readInt("Booking ID to assign: "));
        Service service = booking == null ? null : data.serviceById(booking.serviceId);
        if (booking == null || service == null || !service.businessName.equalsIgnoreCase(owner.businessName)
                || !booking.status.equals("CONFIRMED")) throw new BookingException("Confirmed business booking not found.");
        showBusinessStaff(owner.businessName);
        int staffId = readInt("Staff ID (0 to unassign): ");
        if (staffId == 0) {
            booking.staffId = 0;
            System.out.println("Booking is unassigned.");
            return;
        }
        Staff member = data.staffById(staffId);
        if (member == null || !member.businessName.equalsIgnoreCase(owner.businessName) || !member.available) {
            throw new BookingException("Choose an available staff member belonging to your business.");
        }
        if (data.staffHasApprovedLeave(member.id, booking.start.toLocalDate())
                || data.staffHasConflict(member.id, booking.start, service.durationMinutes, booking.id)) {
            throw new BookingException("The staff member is on leave or has an overlapping booking.");
        }
        booking.staffId = member.id;
        System.out.println("Assigned to " + member.name + ".");
    }

    /** Reschedules, cancels, completes, or marks a booking no-show for the owner's business. */
    private void manageBooking(BusinessOwner owner) throws BookingException {
        showBusinessBookings(owner.businessName);
        Booking booking = data.bookingById(readInt("Booking ID to manage: "));
        Service service = booking == null ? null : data.serviceById(booking.serviceId);
        if (booking == null || service == null || !service.businessName.equalsIgnoreCase(owner.businessName)) {
            throw new BookingException("Booking not found for this business.");
        }
        System.out.println("1. Reschedule  2. Cancel  3. Complete  4. Mark no-show");
        int action = readInt("Choose: ");
        if (action == 1) {
            if (!booking.status.equals("CONFIRMED")) throw new BookingException("Only confirmed bookings can move.");
            LocalDateTime start = readDateTime("New start time (YYYY-MM-DDTHH:MM): ");
            if (!start.isAfter(LocalDateTime.now())) throw new BookingException("Choose a future time.");
            if (!data.isSlotOpen(service, start, service.durationMinutes)) {
                throw new BookingException("That time overlaps a booking for this business.");
            }
            if (booking.staffId != 0 && (data.staffHasApprovedLeave(booking.staffId, start.toLocalDate())
                    || data.staffHasConflict(booking.staffId, start, service.durationMinutes, booking.id))) {
                throw new BookingException("Assigned staff is unavailable at that time.");
            }
            booking.start = start;
            System.out.println("Booking rescheduled to " + start + ".");
        } else if (action == 2) {
            if (!booking.status.equals("CONFIRMED")) throw new BookingException("Only confirmed bookings can be cancelled.");
            booking.status = "CANCELLED";
            System.out.println("Booking cancelled.");
        } else if (action == 3 || action == 4) {
            finishBooking(booking, service, action == 3 ? "COMPLETED" : "NO_SHOW");
            System.out.println("Booking status changed to " + booking.status + ".");
        } else {
            System.out.println("Choose one of the listed options.");
        }
    }

    private void managePromotions(BusinessOwner owner) {
        System.out.println("1. List promotions  2. Add promotion  3. Activate/deactivate");
        int action = readInt("Choose: ");
        if (action == 1) {
            showOwnerPromotions(owner.businessName);
        } else if (action == 2) {
            String code = DataStore.clean(required("Promotion code: "));
            double percent = readDouble("Discount percentage (1-100): ");
            if (percent <= 0 || percent > 100) throw new IllegalArgumentException("Discount must be from 1 to 100.");
            for (int i = 0; i < data.promotionCount; i++) {
                Promotion current = data.promotions[i];
                if (current.businessName.equalsIgnoreCase(owner.businessName)
                        && current.code.equalsIgnoreCase(code)) {
                    throw new IllegalArgumentException("That code already exists for this business.");
                }
            }
            data.add(new Promotion(data.nextPromotionId(), owner.businessName, code, percent, true));
            System.out.println("Promotion " + code + " is active.");
        } else if (action == 3) {
            showOwnerPromotions(owner.businessName);
            int id = readInt("Promotion ID: ");
            Promotion promotion = promotionById(id);
            if (promotion == null || !promotion.businessName.equalsIgnoreCase(owner.businessName)) {
                System.out.println("Promotion not found.");
            } else {
                promotion.active = !promotion.active;
                System.out.println("Promotion is now " + (promotion.active ? "active." : "inactive."));
            }
        } else {
            System.out.println("Choose one of the listed options.");
        }
    }

    private void showOwnerPromotions(String businessName) {
        int count = 0;
        for (int i = 0; i < data.promotionCount; i++) {
            Promotion promotion = data.promotions[i];
            if (promotion.businessName.equalsIgnoreCase(businessName)) {
                System.out.println("#" + promotion.id + " " + promotion.code + " — "
                        + promotion.percent + "% — " + (promotion.active ? "active" : "inactive"));
                count++;
            }
        }
        if (count == 0) System.out.println("No promotions.");
    }

    private Promotion promotionById(int id) {
        for (int i = 0; i < data.promotionCount; i++) if (data.promotions[i].id == id) return data.promotions[i];
        return null;
    }

    private void manageLeave(BusinessOwner owner) throws BookingException {
        int count = 0;
        for (int i = 0; i < data.leaveRequestCount; i++) {
            LeaveRequest leave = data.leaveRequests[i];
            Staff member = data.staffById(leave.staffId);
            if (member != null && member.businessName.equalsIgnoreCase(owner.businessName)) {
                System.out.println("#" + leave.id + " " + member.name + " — " + leave.date + " — "
                        + leave.reason + " — " + leave.status);
                count++;
            }
        }
        if (count == 0) {
            System.out.println("No leave requests.");
            return;
        }
        int id = readInt("Leave request ID to decide (0 to return): ");
        if (id == 0) return;
        LeaveRequest selected = null;
        for (int i = 0; i < data.leaveRequestCount; i++) {
            LeaveRequest leave = data.leaveRequests[i];
            Staff member = data.staffById(leave.staffId);
            if (leave.id == id && member != null && member.businessName.equalsIgnoreCase(owner.businessName)) {
                selected = leave;
                break;
            }
        }
        if (selected == null || !selected.status.equals("PENDING")) {
            throw new BookingException("Pending leave request not found.");
        }
        System.out.println("1. Approve  2. Reject");
        int decision = readInt("Choose: ");
        if (decision == 1) selected.status = "APPROVED";
        else if (decision == 2) selected.status = "REJECTED";
        else throw new BookingException("Choose approve or reject.");
        System.out.println("Leave request " + selected.status.toLowerCase() + ".");
    }

    private void showBusinessReviews(String businessName) {
        int count = 0;
        for (int i = 0; i < data.reviewCount; i++) {
            Review review = data.reviews[i];
            Booking booking = data.bookingById(review.bookingId);
            Service service = booking == null ? null : data.serviceById(booking.serviceId);
            if (service != null && service.businessName.equalsIgnoreCase(businessName)) {
                Customer customer = data.customerById(review.customerId);
                System.out.println((customer == null ? "Customer" : customer.name) + " — "
                        + review.rating + "/5 — " + review.comment);
                count++;
            }
        }
        if (count == 0) System.out.println("No reviews yet.");
    }

    private void writeReport(BusinessOwner owner) {
        try {
            Path report = reports.writeBusinessReport(data, owner.businessName);
            System.out.println("Report written to " + report + ".");
        } catch (IOException exception) {
            System.out.println("Could not write report: " + exception.getMessage());
        }
    }

    /** Provides schedule, availability, leave, and assigned-booking actions to staff. */
    private void staffMenu(Staff member) {
        while (running) {
            System.out.println("\n--- Staff menu: " + member.name + " (" + member.businessName + ") ---");
            System.out.println("Availability: " + (member.available ? "available" : "unavailable"));
            System.out.println("1. View schedule  2. Toggle availability  3. Request leave");
            System.out.println("4. View leave requests  5. Complete/no-show booking  0. Log out");
            int choice = readInt("Choose: ");
            if (!running || choice == 0) break;
            try {
                switch (choice) {
                    case 1 -> showStaffSchedule(member);
                    case 2 -> {
                        member.available = !member.available;
                        System.out.println("Availability is now " + (member.available ? "available." : "unavailable."));
                    }
                    case 3 -> requestLeave(member);
                    case 4 -> showStaffLeaves(member);
                    case 5 -> finishAssignedBooking(member);
                    default -> System.out.println("Choose one of the listed options.");
                }
            } catch (BookingException | IllegalArgumentException | IllegalStateException exception) {
                System.out.println("Action not completed: " + exception.getMessage());
            }
            saveRecords();
        }
    }

    private void showStaffSchedule(Staff member) {
        int count = 0;
        for (int i = 0; i < data.bookingCount; i++) {
            Booking booking = data.bookings[i];
            if (booking.staffId == member.id) {
                showBooking(booking);
                count++;
            }
        }
        if (count == 0) System.out.println("No bookings are assigned to you.");
    }

    /** Creates a pending leave request for manager review. */
    private void requestLeave(Staff member) {
        LocalDate date = readDate("Unavailable date (YYYY-MM-DD): ");
        if (!date.isAfter(LocalDate.now().minusDays(1))) {
            System.out.println("Choose today or a future date.");
            return;
        }
        String reason = DataStore.clean(required("Reason: "));
        data.add(new LeaveRequest(data.nextLeaveId(), member.id, date, reason, "PENDING"));
        System.out.println("Leave request submitted for manager approval.");
    }

    private void showStaffLeaves(Staff member) {
        int count = 0;
        for (int i = 0; i < data.leaveRequestCount; i++) {
            LeaveRequest leave = data.leaveRequests[i];
            if (leave.staffId == member.id) {
                System.out.println("#" + leave.id + " " + leave.date + " — " + leave.reason + " — " + leave.status);
                count++;
            }
        }
        if (count == 0) System.out.println("You have no leave requests.");
    }

    /** Changes a booking's outcome only when it is assigned to this staff member. */
    private void finishAssignedBooking(Staff member) throws BookingException {
        showStaffSchedule(member);
        Booking booking = data.bookingById(readInt("Booking ID: "));
        Service service = booking == null ? null : data.serviceById(booking.serviceId);
        if (booking == null || booking.staffId != member.id || service == null
                || !service.businessName.equalsIgnoreCase(member.businessName)) {
            throw new BookingException("That booking is not assigned to you.");
        }
        System.out.println("1. Complete  2. Mark no-show");
        int action = readInt("Choose: ");
        if (action != 1 && action != 2) throw new BookingException("Choose complete or no-show.");
        finishBooking(booking, service, action == 1 ? "COMPLETED" : "NO_SHOW");
        System.out.println("Booking status changed to " + booking.status + ".");
    }

    /** Enforces assignment ownership and the rule that a slot must have ended. */
    private void finishBooking(Booking booking, Service service, String newStatus) throws BookingException {
        if (!booking.status.equals("CONFIRMED")) throw new BookingException("Only confirmed bookings can be completed.");
        if (LocalDateTime.now().isBefore(booking.start.plusMinutes(service.durationMinutes))) {
            throw new SlotNotFinishedException("The service slot has not ended yet.");
        }
        booking.status = newStatus;
    }

    private void showBooking(Booking booking) {
        Service service = data.serviceById(booking.serviceId);
        Customer customer = data.customerById(booking.customerId);
        Staff member = data.staffById(booking.staffId);
        System.out.println("#" + booking.id + " | " + (service == null ? "removed service" : service.name)
                + " | " + (customer == null ? "unknown customer" : customer.name)
                + " | " + booking.start + " | " + booking.status + " | staff: "
                + (member == null ? "unassigned" : member.name) + " | RM " + String.format("%.2f", booking.total));
    }

    private boolean containsIgnoreCase(String text, String query) {
        return text.toLowerCase().contains(query.toLowerCase());
    }

    private String required(String prompt) {
        String value = read(prompt).trim();
        while (value.isEmpty() && running) value = read("This field is required: ").trim();
        if (!running) throw new IllegalStateException("Input ended before the required value was entered.");
        return value;
    }

    private String read(String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) {
            running = false;
            return "";
        }
        return scanner.nextLine();
    }

    private int readInt(String prompt) {
        while (running) {
            String value = read(prompt).trim();
            if (!running) return 0;
            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException exception) {
                System.out.println("Enter a whole number.");
            }
        }
        return 0;
    }

    private double readDouble(String prompt) {
        while (running) {
            String value = read(prompt).trim();
            if (!running) return 0;
            try {
                return Double.parseDouble(value);
            } catch (NumberFormatException exception) {
                System.out.println("Enter a valid number.");
            }
        }
        return 0;
    }

    private LocalDateTime readDateTime(String prompt) {
        while (running) {
            String value = read(prompt).trim();
            try {
                return LocalDateTime.parse(value);
            } catch (DateTimeParseException exception) {
                System.out.println("Use ISO format, for example 2027-04-15T14:30.");
            }
        }
        return LocalDateTime.now();
    }

    private LocalDate readDate(String prompt) {
        while (running) {
            String value = read(prompt).trim();
            try {
                return LocalDate.parse(value);
            } catch (DateTimeParseException exception) {
                System.out.println("Use YYYY-MM-DD.");
            }
        }
        return LocalDate.now();
    }

    private boolean yesNo(String prompt) {
        while (running) {
            String answer = read(prompt).trim();
            if (answer.equalsIgnoreCase("y") || answer.equalsIgnoreCase("yes")) return true;
            if (answer.equalsIgnoreCase("n") || answer.equalsIgnoreCase("no")) return false;
            System.out.println("Enter y or n.");
        }
        return false;
    }

    private void saveRecords() {
        try {
            repository.save(data);
        } catch (IOException exception) {
            System.err.println("Could not save application records: " + exception.getMessage());
        }
    }
}
