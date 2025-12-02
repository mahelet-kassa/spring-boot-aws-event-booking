package com.eventbooking.repository;

import com.eventbooking.entity.Event;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface EventRepository extends JpaRepository<Event, Long> {
    List<Event> findByStatus(Event.EventStatus status);
    
    @Query("SELECT e FROM Event e WHERE e.status = 'ACTIVE' AND e.eventDate > :now ORDER BY e.eventDate ASC")
    List<Event> findUpcomingEvents(LocalDateTime now);
    
    Optional<Event> findByIdAndStatus(Long id, Event.EventStatus status);
}

