package com.eventbooking.service;

import com.eventbooking.dto.BookingRequestDTO;
import com.eventbooking.dto.BookingResponseDTO;
import com.eventbooking.entity.Booking;
import com.eventbooking.entity.Event;
import com.eventbooking.repository.BookingRepository;
import com.eventbooking.repository.EventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookingService {
    private final BookingRepository bookingRepository;
    private final EventRepository eventRepository;
    private final SqsMessageService sqsMessageService;

    @Transactional
    public BookingResponseDTO createBooking(Long eventId, BookingRequestDTO request) {
        log.info("Creating booking for event ID: {} by email: {}", eventId, request.getEmail());
        
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new RuntimeException("Event not found with id: " + eventId));
        
        if (event.getStatus() != Event.EventStatus.ACTIVE) {
            throw new RuntimeException("Event is not active");
        }
        
        if (event.isFull()) {
            throw new RuntimeException("Event is full");
        }
        
        if (bookingRepository.existsByEventIdAndEmail(eventId, request.getEmail())) {
            throw new RuntimeException("Already registered for this event");
        }
        
        String confirmationCode = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        
        Booking booking = Booking.builder()
                .event(event)
                .email(request.getEmail())
                .name(request.getName())
                .status(Booking.BookingStatus.PENDING)
                .confirmationCode(confirmationCode)
                .build();
        
        Booking saved = bookingRepository.save(booking);
        event.incrementRegistrations();
        eventRepository.save(event);
        
        // Send message to SQS for async processing
        sqsMessageService.sendBookingMessage(saved.getId(), eventId, request.getEmail(), 
                request.getName(), confirmationCode);
        
        log.info("Booking created with ID: {} and confirmation code: {}", saved.getId(), confirmationCode);
        
        return BookingResponseDTO.builder()
                .id(saved.getId())
                .eventId(event.getId())
                .eventTitle(event.getTitle())
                .email(saved.getEmail())
                .name(saved.getName())
                .status(saved.getStatus().name())
                .confirmationCode(saved.getConfirmationCode())
                .createdAt(saved.getCreatedAt())
                .build();
    }

    @Transactional
    public void cancelBooking(Long bookingId) {
        log.info("Cancelling booking with ID: {}", bookingId);
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Booking not found with id: " + bookingId));
        
        booking.setStatus(Booking.BookingStatus.CANCELLED);
        bookingRepository.save(booking);
        
        Event event = booking.getEvent();
        event.decrementRegistrations();
        eventRepository.save(event);
        
        log.info("Booking cancelled: {}", bookingId);
    }

    @Transactional(readOnly = true)
    public List<BookingResponseDTO> getBookingsByEvent(Long eventId) {
        return bookingRepository.findByEventId(eventId).stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<BookingResponseDTO> getBookingsByEmail(String email) {
        return bookingRepository.findByEmail(email).stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    private BookingResponseDTO toDTO(Booking booking) {
        return BookingResponseDTO.builder()
                .id(booking.getId())
                .eventId(booking.getEvent().getId())
                .eventTitle(booking.getEvent().getTitle())
                .email(booking.getEmail())
                .name(booking.getName())
                .status(booking.getStatus().name())
                .confirmationCode(booking.getConfirmationCode())
                .createdAt(booking.getCreatedAt())
                .build();
    }
}

