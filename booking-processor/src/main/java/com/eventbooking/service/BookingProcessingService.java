package com.eventbooking.service;

import com.eventbooking.entity.Booking;
import com.eventbooking.entity.Event;
import com.eventbooking.repository.BookingRepository;
import com.eventbooking.repository.EventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookingProcessingService {
    private final BookingRepository bookingRepository;
    private final EventRepository eventRepository;
    private final SnsNotificationService snsNotificationService;

    @Transactional
    public void processBookingConfirmation(Map<String, Object> messageBody) {
        Long bookingId = Long.valueOf(messageBody.get("bookingId").toString());
        Long eventId = Long.valueOf(messageBody.get("eventId").toString());
        String email = (String) messageBody.get("email");
        String name = (String) messageBody.get("name");
        String confirmationCode = (String) messageBody.get("confirmationCode");
        
        log.info("Processing booking confirmation for booking ID: {}", bookingId);
        
        // Update booking status to CONFIRMED
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Booking not found: " + bookingId));
        
        if (booking.getStatus() != Booking.BookingStatus.PENDING) {
            log.warn("Booking {} is not in PENDING status, current status: {}", 
                    bookingId, booking.getStatus());
            return;
        }
        
        bookingRepository.updateStatus(bookingId, Booking.BookingStatus.CONFIRMED);
        log.info("Booking {} confirmed", bookingId);
        
        // Get event details for email
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new RuntimeException("Event not found: " + eventId));
        
        // Send confirmation email via SNS
        snsNotificationService.sendBookingConfirmationEmail(
                email, name, event.getTitle(), event.getLocation(), 
                event.getEventDate(), confirmationCode);
        
        log.info("Booking confirmation processed and email sent for booking ID: {}", bookingId);
    }
}

