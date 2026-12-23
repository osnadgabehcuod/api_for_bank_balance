package com.example.demo.dto;

//import java.math.BigDecimal;
import java.time.Instant;

public class TransferCompletedEvent {
    private Double amount;
    private String idempotencyKey;
    private String currency;
    private Long sourceAccountId;
    private Long targetAccountId;
    private Instant timestamp;

    public TransferCompletedEvent(Double amount, String idempotencyKey, String currency, Long sourceAccountId, Long targetAccountId){}

    public TransferCompletedEvent(String idempotencyKey,
                                  String currency, Double amount,
                                  Long sourceAccountId, Long targetAccountId, Instant timestamp){
        this.timestamp = Instant.now();
        this.amount = amount;
        this.currency = currency;
        this.targetAccountId = targetAccountId;
        this.sourceAccountId =  sourceAccountId;
        this.idempotencyKey = idempotencyKey;
    }
    //getters for the event payload
    public Double getAmount() {
        return amount;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public String getCurrency() {
        return currency;
    }

    public Long getSourceAccountId() {
        return sourceAccountId;
    }

    public Long getTargetAccountId() {
        return targetAccountId;
    }

    public Instant getTimestamp() {
        return timestamp;
    }
}