package com.eventbooking.processor;

import com.eventbooking.service.BookingProcessingService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class SqsMessageProcessor {
    private final SqsConsumer sqsConsumer;
    private final BookingProcessingService bookingProcessingService;
    private final ObjectMapper objectMapper;
    
    @Value("${processor.enabled:true}")
    private boolean processorEnabled;

    @Scheduled(fixedDelayString = "${processor.poll-interval:5000}")
    public void processMessages() {
        if (!processorEnabled) {
            return;
        }
        
        try {
            sqsConsumer.receiveMessages().forEach(message -> {
                try {
                    log.info("Processing message: {}", message.getMessageId());
                    Map<String, Object> messageBody = objectMapper.readValue(
                            message.getBody(), 
                            Map.class);
                    
                    String action = (String) messageBody.get("action");
                    if ("CONFIRM_BOOKING".equals(action)) {
                        bookingProcessingService.processBookingConfirmation(messageBody);
                    }
                    
                    sqsConsumer.deleteMessage(message.getReceiptHandle());
                    log.info("Message processed and deleted: {}", message.getMessageId());
                } catch (Exception e) {
                    log.error("Error processing message: {}", message.getMessageId(), e);
                    // Message will become visible again after visibility timeout
                }
            });
        } catch (Exception e) {
            log.error("Error in message processing loop", e);
        }
    }
}

