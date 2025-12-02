package com.eventbooking.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingResponseDTO {
    private Long id;
    private Long eventId;
    private String eventTitle;
    private String email;
    private String name;
    private String status;
    private String confirmationCode;
    private LocalDateTime createdAt;
}

