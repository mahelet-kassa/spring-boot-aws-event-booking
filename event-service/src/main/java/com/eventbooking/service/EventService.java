package com.eventbooking.service;

import com.eventbooking.dto.EventDTO;
import com.eventbooking.entity.Event;
import com.eventbooking.repository.EventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class EventService {
    private final EventRepository eventRepository;

    @Transactional
    public EventDTO createEvent(EventDTO eventDTO) {
        log.info("Creating event: {}", eventDTO.getTitle());
        Event event = Event.builder()
                .title(eventDTO.getTitle())
                .description(eventDTO.getDescription())
                .eventDate(eventDTO.getEventDate())
                .location(eventDTO.getLocation())
                .maxCapacity(eventDTO.getMaxCapacity())
                .currentRegistrations(0)
                .status(Event.EventStatus.ACTIVE)
                .build();
        
        Event saved = eventRepository.save(event);
        log.info("Event created with ID: {}", saved.getId());
        return EventDTO.fromEntity(saved);
    }

    @Transactional(readOnly = true)
    public List<EventDTO> getAllEvents() {
        return eventRepository.findAll().stream()
                .map(EventDTO::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<EventDTO> getUpcomingEvents() {
        return eventRepository.findUpcomingEvents(LocalDateTime.now()).stream()
                .map(EventDTO::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public EventDTO getEventById(Long id) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Event not found with id: " + id));
        return EventDTO.fromEntity(event);
    }

    @Transactional
    public EventDTO updateEvent(Long id, EventDTO eventDTO) {
        log.info("Updating event with ID: {}", id);
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Event not found with id: " + id));
        
        event.setTitle(eventDTO.getTitle());
        event.setDescription(eventDTO.getDescription());
        event.setEventDate(eventDTO.getEventDate());
        event.setLocation(eventDTO.getLocation());
        event.setMaxCapacity(eventDTO.getMaxCapacity());
        
        Event updated = eventRepository.save(event);
        log.info("Event updated: {}", updated.getId());
        return EventDTO.fromEntity(updated);
    }

    @Transactional
    public void deleteEvent(Long id) {
        log.info("Deleting event with ID: {}", id);
        if (!eventRepository.existsById(id)) {
            throw new RuntimeException("Event not found with id: " + id);
        }
        eventRepository.deleteById(id);
        log.info("Event deleted: {}", id);
    }

    @Transactional(readOnly = true)
    public Event getEventEntity(Long id) {
        return eventRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Event not found with id: " + id));
    }
}

