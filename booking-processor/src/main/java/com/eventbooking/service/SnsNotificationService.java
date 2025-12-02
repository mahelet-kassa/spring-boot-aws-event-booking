package com.eventbooking.service;

import com.amazonaws.services.sns.AmazonSNS;
import com.amazonaws.services.sns.model.PublishRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class SnsNotificationService {
    private final AmazonSNS snsClient;
    private final ObjectMapper objectMapper;
    
    @Value("${aws.sns.topic-arn}")
    private String topicArn;
    
    private static final DateTimeFormatter DATE_FORMATTER = 
            DateTimeFormatter.ofPattern("MMMM dd, yyyy 'at' hh:mm a");

    public void sendBookingConfirmationEmail(String email, String name, String eventTitle,
                                            String location, java.time.LocalDateTime eventDate,
                                            String confirmationCode) {
        try {
            String subject = "Event Booking Confirmation - " + eventTitle;
            String messageBody = buildEmailBody(name, eventTitle, location, eventDate, confirmationCode);
            
            Map<String, String> messageAttributes = new HashMap<>();
            messageAttributes.put("email", email);
            messageAttributes.put("subject", subject);
            
            // For SNS email subscription, we send the message with email in attributes
            // The actual email sending is handled by SNS subscription
            String message = String.format(
                    "{\"default\": \"%s\", \"email\": \"%s\"}",
                    messageBody.replace("\"", "\\\""),
                    messageBody.replace("\"", "\\\"")
            );
            
            PublishRequest request = new PublishRequest()
                    .withTopicArn(topicArn)
                    .withMessage(message)
                    .withSubject(subject)
                    .withMessageStructure("json");
            
            snsClient.publish(request);
            log.info("Booking confirmation email sent to: {}", email);
        } catch (Exception e) {
            log.error("Error sending booking confirmation email to: {}", email, e);
            throw new RuntimeException("Failed to send confirmation email", e);
        }
    }
    
    private String buildEmailBody(String name, String eventTitle, String location,
                                 java.time.LocalDateTime eventDate, String confirmationCode) {
        return String.format(
                "Dear %s,\n\n" +
                "Your booking has been confirmed!\n\n" +
                "Event Details:\n" +
                "Title: %s\n" +
                "Date: %s\n" +
                "Location: %s\n\n" +
                "Confirmation Code: %s\n\n" +
                "Please keep this confirmation code for your records.\n\n" +
                "We look forward to seeing you at the event!\n\n" +
                "Best regards,\n" +
                "Event Booking System",
                name, eventTitle, eventDate.format(DATE_FORMATTER), location, confirmationCode
        );
    }
}

