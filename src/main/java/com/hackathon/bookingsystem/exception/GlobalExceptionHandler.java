package com.hackathon.bookingsystem.exception;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/**
 * Central catcher for all custom exceptions — every controller benefits.
 * Converts typed exceptions into clean JSON errors for the frontend.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BookingException.class)
    public ResponseEntity<Map<String, Object>> handleBooking(BookingException e) {
        return ResponseEntity.badRequest().body(Map.of(
                "error", e.getMessage(),
                "errorCode", e.getErrorCode(),
                "custom", true));
    }

    @ExceptionHandler(DoubleBookingException.class)
    public ResponseEntity<Map<String, Object>> handleDoubleBooking(DoubleBookingException e) {
        return ResponseEntity.status(409).body(Map.of("error", e.getMessage(), "errorCode", e.getErrorCode()));
    }

    @ExceptionHandler(SlotNotFinishedException.class)
    public ResponseEntity<Map<String, Object>> handleSlotNotFinished(SlotNotFinishedException e) {
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage(), "errorCode", e.getErrorCode()));
    }

    @ExceptionHandler(InvalidPromotionException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidPromotion(InvalidPromotionException e) {
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage(), "errorCode", e.getErrorCode()));
    }

    @ExceptionHandler(NotCustomerException.class)
    public ResponseEntity<Map<String, Object>> handleNotCustomer(NotCustomerException e) {
        return ResponseEntity.status(403).body(Map.of("error", e.getMessage(), "errorCode", e.getErrorCode()));
    }

    @ExceptionHandler(PolicyViolationException.class)
    public ResponseEntity<Map<String, Object>> handlePolicy(PolicyViolationException e) {
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage(), "errorCode", e.getErrorCode()));
    }
}
