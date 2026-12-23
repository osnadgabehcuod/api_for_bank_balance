package com.example.demo.service;

import com.example.demo.dto.TransferCompletedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class NotificationConsumer {
    private static final Logger log = LoggerFactory.getLogger(NotificationConsumer.class);

    @KafkaListener(topics = "transfer-events", groupId = "bank-receipt-group")
    public void handleTransferCompleted(TransferCompletedEvent event){
        log.info("==================================================");
        log.info("ASYNC RECEIPT GENERATED [Kafka Consumer]");
        log.info("Transaction Ref : {}", event.getIdempotencyKey());
        log.info("Amount Moved    : {} {}", event.getCurrency(), event.getAmount());
        log.info("From Account ID : {} --> To Account ID : {}", event.getSourceAccountId(), event.getTargetAccountId());
        log.info("Timestamp       : {}", event.getTimestamp());
        log.info("==================================================");
    }
}