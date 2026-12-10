package com.example.wallet.dto;
import com.example.wallet.entity.TransactionType;
import java.time.LocalDateTime;

public class TransactionResponse {
    private Long id;
    private String senderAccountNumber;
    private String receiverAccountNumber;
    private Long amountInPaise;
    private TransactionType transactionType;
    private LocalDateTime createdAt;

    public TransactionResponse() {
    }

    public TransactionResponse(Long id, String senderAccountNumber, String receiverAccountNumber, Long amountInPaise, TransactionType transactionType, LocalDateTime createdAt) {
        this.id = id;
        this.senderAccountNumber = senderAccountNumber;
        this.receiverAccountNumber = receiverAccountNumber;
        this.amountInPaise = amountInPaise;
        this.transactionType = transactionType;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getSenderAccountNumber() {
        return senderAccountNumber;
    }

    public String getReceiverAccountNumber() {
        return receiverAccountNumber;
    }

    public Long getAmountInPaise() {
        return amountInPaise;
    }

    public TransactionType getTransactionType() {
        return transactionType;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
