package com.eventbooking.processor;

import com.amazonaws.services.sqs.AmazonSQS;
import com.amazonaws.services.sqs.model.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class SqsConsumer {
    private final AmazonSQS sqsClient;
    
    @Value("${aws.sqs.queue-url}")
    private String queueUrl;
    
    @Value("${aws.sqs.long-poll-timeout:20}")
    private int longPollTimeout;
    
    @Value("${aws.sqs.max-messages:10}")
    private int maxMessages;

    public List<Message> receiveMessages() {
        try {
            ReceiveMessageRequest request = new ReceiveMessageRequest()
                    .withQueueUrl(queueUrl)
                    .withMaxNumberOfMessages(maxMessages)
                    .withWaitTimeSeconds(longPollTimeout)
                    .withVisibilityTimeout(30)
                    .withMessageAttributeNames("All");
            
            ReceiveMessageResult result = sqsClient.receiveMessage(request);
            List<Message> messages = result.getMessages();
            
            if (!messages.isEmpty()) {
                log.info("Received {} messages from SQS", messages.size());
            }
            
            return messages;
        } catch (Exception e) {
            log.error("Error receiving messages from SQS", e);
            return List.of();
        }
    }

    public void deleteMessage(String receiptHandle) {
        try {
            DeleteMessageRequest request = new DeleteMessageRequest()
                    .withQueueUrl(queueUrl)
                    .withReceiptHandle(receiptHandle);
            
            sqsClient.deleteMessage(request);
            log.debug("Message deleted: {}", receiptHandle);
        } catch (Exception e) {
            log.error("Error deleting message from SQS", e);
            throw new RuntimeException("Failed to delete message", e);
        }
    }
}

