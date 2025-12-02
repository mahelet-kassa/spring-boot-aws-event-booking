package com.eventbooking.service;

import com.amazonaws.services.sqs.AmazonSQS;
import com.amazonaws.services.sqs.model.SendMessageRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class SqsMessageService {
    private final AmazonSQS sqsClient;
    private final ObjectMapper objectMapper;
    
    @Value("${aws.sqs.queue-url}")
    private String queueUrl;

    public void sendBookingMessage(Long bookingId, Long eventId, String email, 
                                   String name, String confirmationCode) {
        try {
            Map<String, Object> messageBody = new HashMap<>();
            messageBody.put("bookingId", bookingId);
            messageBody.put("eventId", eventId);
            messageBody.put("email", email);
            messageBody.put("name", name);
            messageBody.put("confirmationCode", confirmationCode);
            messageBody.put("action", "CONFIRM_BOOKING");
            
            String messageBodyJson = objectMapper.writeValueAsString(messageBody);
            
            SendMessageRequest request = new SendMessageRequest()
                    .withQueueUrl(queueUrl)
                    .withMessageBody(messageBodyJson)
                    .withMessageAttributes(createMessageAttributes(bookingId, eventId));
            
            sqsClient.sendMessage(request);
            log.info("Booking message sent to SQS for booking ID: {}", bookingId);
        } catch (Exception e) {
            log.error("Error sending message to SQS for booking ID: {}", bookingId, e);
            throw new RuntimeException("Failed to send booking message", e);
        }
    }
    
    private Map<String, com.amazonaws.services.sqs.model.MessageAttributeValue> createMessageAttributes(
            Long bookingId, Long eventId) {
        Map<String, com.amazonaws.services.sqs.model.MessageAttributeValue> attributes = new HashMap<>();
        
        attributes.put("bookingId", new com.amazonaws.services.sqs.model.MessageAttributeValue()
                .withDataType("Number")
                .withStringValue(bookingId.toString()));
        
        attributes.put("eventId", new com.amazonaws.services.sqs.model.MessageAttributeValue()
                .withDataType("Number")
                .withStringValue(eventId.toString()));
        
        return attributes;
    }
}

