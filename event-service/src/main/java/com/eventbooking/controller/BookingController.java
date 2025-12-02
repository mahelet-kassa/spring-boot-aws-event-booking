package com.eventbooking.controller;

import com.eventbooking.dto.BookingRequestDTO;
import com.eventbooking.dto.BookingResponseDTO;
import com.eventbooking.service.BookingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Slf4j
public class BookingController {
    private final BookingService bookingService;

    @PostMapping("/events/{eventId}/register")
    public ResponseEntity<BookingResponseDTO> registerForEvent(
            @PathVariable Long eventId,
            @Valid @RequestBody BookingRequestDTO request) {
        log.info("POST /api/events/{}/register - Email: {}", eventId, request.getEmail());
        BookingResponseDTO booking = bookingService.createBooking(eventId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(booking);
    }

    @DeleteMapping("/bookings/{id}")
    public ResponseEntity<Void> cancelBooking(@PathVariable Long id) {
        log.info("DELETE /api/bookings/{}", id);
        bookingService.cancelBooking(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/events/{eventId}/bookings")
    public ResponseEntity<List<BookingResponseDTO>> getEventBookings(@PathVariable Long eventId) {
        log.info("GET /api/events/{}/bookings", eventId);
        List<BookingResponseDTO> bookings = bookingService.getBookingsByEvent(eventId);
        return ResponseEntity.ok(bookings);
    }

    @GetMapping("/bookings")
    public ResponseEntity<List<BookingResponseDTO>> getBookingsByEmail(
            @RequestParam String email) {
        log.info("GET /api/bookings?email={}", email);
        List<BookingResponseDTO> bookings = bookingService.getBookingsByEmail(email);
        return ResponseEntity.ok(bookings);
    }
}

