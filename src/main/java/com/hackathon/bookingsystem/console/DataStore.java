package com.hackathon.bookingsystem.console;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * In-memory repository. Every runtime domain record is held in its own fixed
 * array with a dedicated count; searches and removals are explicit loops.
 */
final class DataStore {
    static final int CAPACITY = 1000;

    final Customer[] customers = new Customer[CAPACITY];
    int customerCount;
    final BusinessOwner[] owners = new BusinessOwner[CAPACITY];
    int ownerCount;
    final Staff[] staff = new Staff[CAPACITY];
    int staffCount;
    final Service[] services = new Service[CAPACITY];
    int serviceCount;
    final Booking[] bookings = new Booking[CAPACITY];
    int bookingCount;
    final Review[] reviews = new Review[CAPACITY];
    int reviewCount;
    final Promotion[] promotions = new Promotion[CAPACITY];
    int promotionCount;
    final LeaveRequest[] leaveRequests = new LeaveRequest[CAPACITY];
    int leaveRequestCount;

    Customer customerById(int id) {
        for (int i = 0; i < customerCount; i++) {
            if (customers[i].id == id) return customers[i];
        }
        return null;
    }

    BusinessOwner ownerById(int id) {
        for (int i = 0; i < ownerCount; i++) {
            if (owners[i].id == id) return owners[i];
        }
        return null;
    }

    Staff staffById(int id) {
        for (int i = 0; i < staffCount; i++) {
            if (staff[i].id == id) return staff[i];
        }
        return null;
    }

    Service serviceById(int id) {
        for (int i = 0; i < serviceCount; i++) {
            if (services[i].id == id) return services[i];
        }
        return null;
    }

    Booking bookingById(int id) {
        for (int i = 0; i < bookingCount; i++) {
            if (bookings[i].id == id) return bookings[i];
        }
        return null;
    }

    int nextCustomerId() { return nextId(customers, customerCount, 0); }
    int nextOwnerId() { return nextId(owners, ownerCount, 0); }
    int nextStaffId() { return nextId(staff, staffCount, 0); }
    int nextServiceId() { return nextId(services, serviceCount, 0); }
    int nextBookingId() { return nextId(bookings, bookingCount, 0); }
    int nextReviewId() { return nextId(reviews, reviewCount, 0); }
    int nextPromotionId() { return nextId(promotions, promotionCount, 0); }
    int nextLeaveId() { return nextId(leaveRequests, leaveRequestCount, 0); }

    private int nextId(Object[] records, int count, int maximum) {
        for (int i = 0; i < count; i++) {
            int id;
            Object record = records[i];
            if (record instanceof User user) id = user.id;
            else if (record instanceof Service service) id = service.id;
            else if (record instanceof Booking booking) id = booking.id;
            else if (record instanceof Review review) id = review.id;
            else if (record instanceof Promotion promotion) id = promotion.id;
            else if (record instanceof LeaveRequest leave) id = leave.id;
            else continue;
            if (id > maximum) maximum = id;
        }
        return maximum + 1;
    }

    void add(Customer value) { customerCount = append(customers, customerCount, value); }
    void add(BusinessOwner value) { ownerCount = append(owners, ownerCount, value); }
    void add(Staff value) { staffCount = append(staff, staffCount, value); }
    void add(Service value) { serviceCount = append(services, serviceCount, value); }
    void add(Booking value) { bookingCount = append(bookings, bookingCount, value); }
    void add(Review value) { reviewCount = append(reviews, reviewCount, value); }
    void add(Promotion value) { promotionCount = append(promotions, promotionCount, value); }
    void add(LeaveRequest value) { leaveRequestCount = append(leaveRequests, leaveRequestCount, value); }

    boolean deleteService(int id) {
        for (int i = 0; i < serviceCount; i++) {
            if (services[i].id == id) {
                for (int j = i; j < serviceCount - 1; j++) services[j] = services[j + 1];
                services[--serviceCount] = null;
                return true;
            }
        }
        return false;
    }

    boolean emailExists(String email) {
        String normalized = email.trim().toLowerCase();
        for (int i = 0; i < customerCount; i++) if (customers[i].email.equalsIgnoreCase(normalized)) return true;
        for (int i = 0; i < ownerCount; i++) if (owners[i].email.equalsIgnoreCase(normalized)) return true;
        for (int i = 0; i < staffCount; i++) if (staff[i].email.equalsIgnoreCase(normalized)) return true;
        return false;
    }

    boolean businessExists(String businessName) {
        for (int i = 0; i < ownerCount; i++) {
            if (owners[i].businessName.equalsIgnoreCase(businessName.trim())) return true;
        }
        return false;
    }

    Customer loginCustomer(String email, String password) {
        for (int i = 0; i < customerCount; i++) {
            if (customers[i].email.equalsIgnoreCase(email) && customers[i].password.equals(password)) return customers[i];
        }
        return null;
    }

    BusinessOwner loginOwner(String email, String password) {
        for (int i = 0; i < ownerCount; i++) {
            if (owners[i].email.equalsIgnoreCase(email) && owners[i].password.equals(password)) return owners[i];
        }
        return null;
    }

    Staff loginStaff(String email, String password) {
        for (int i = 0; i < staffCount; i++) {
            if (staff[i].email.equalsIgnoreCase(email) && staff[i].password.equals(password)) return staff[i];
        }
        return null;
    }

    Promotion activePromotion(String code, String businessName) {
        for (int i = 0; i < promotionCount; i++) {
            Promotion promotion = promotions[i];
            if (promotion.active && promotion.code.equalsIgnoreCase(code)
                    && promotion.businessName.equalsIgnoreCase(businessName)) return promotion;
        }
        return null;
    }

    boolean hasReview(int bookingId) {
        for (int i = 0; i < reviewCount; i++) if (reviews[i].bookingId == bookingId) return true;
        return false;
    }

    boolean isSlotOpen(Service service, LocalDateTime start, int durationMinutes) {
        LocalDateTime end = start.plusMinutes(durationMinutes);
        for (int i = 0; i < bookingCount; i++) {
            Booking existing = bookings[i];
            Service bookedService = serviceById(existing.serviceId);
            if (bookedService == null || !existing.status.equals("CONFIRMED")) continue;
            if (!bookedService.businessName.equalsIgnoreCase(service.businessName)) continue;
            LocalDateTime existingEnd = existing.start.plusMinutes(bookedService.durationMinutes);
            if (start.isBefore(existingEnd) && existing.start.isBefore(end)) return false;
        }
        return true;
    }

    boolean staffHasConflict(int staffId, LocalDateTime start, int durationMinutes, int ignoredBookingId) {
        LocalDateTime end = start.plusMinutes(durationMinutes);
        for (int i = 0; i < bookingCount; i++) {
            Booking existing = bookings[i];
            if (existing.staffId != staffId || existing.id == ignoredBookingId
                    || !existing.status.equals("CONFIRMED")) continue;
            Service service = serviceById(existing.serviceId);
            int existingDuration = service == null ? 0 : service.durationMinutes;
            if (start.isBefore(existing.start.plusMinutes(existingDuration))
                    && existing.start.isBefore(end)) return true;
        }
        return false;
    }

    boolean staffHasApprovedLeave(int staffId, LocalDate date) {
        for (int i = 0; i < leaveRequestCount; i++) {
            LeaveRequest leave = leaveRequests[i];
            if (leave.staffId == staffId && leave.date.equals(date) && leave.status.equals("APPROVED")) return true;
        }
        return false;
    }

    static String clean(String value) {
        return value.replace('|', '/').replace('\n', ' ').replace('\r', ' ').trim();
    }

    private <T> int append(T[] records, int count, T value) {
        for (int i = count; i < records.length; i++) {
            if (records[i] == null) {
                records[i] = value;
                return i + 1;
            }
        }
        throw new IllegalStateException("The record limit has been reached.");
    }
}
