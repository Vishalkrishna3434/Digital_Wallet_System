package com.example.wallet.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDateTime;

@Entity
@Table(name = "transactions_db")
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sender_wallet_id")
    private Wallet senderWallet;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "receiver_wallet_id")
    private Wallet receiverWallet;

    @NotNull
    @Positive
    @Column(nullable = false)
    private Long amountInPaise;

    @Column
    private Long senderBalanceAfterInPaise;

    @Column
    private Long receiverBalanceAfterInPaise;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionType transactionType;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public Transaction() {
    }

    public Transaction(Wallet senderWallet,Wallet receiverWallet,Long amountInPaise,Long senderBalanceAfterInPaise,
                       Long receiverBalanceAfterInPaise,TransactionType transactionType) {
        this.senderWallet = senderWallet;
        this.receiverWallet = receiverWallet;
        this.amountInPaise = amountInPaise;
        this.senderBalanceAfterInPaise = senderBalanceAfterInPaise;
        this.receiverBalanceAfterInPaise = receiverBalanceAfterInPaise;
        this.transactionType = transactionType;
    }

    // Getters and Setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Wallet getSenderWallet() {
        return senderWallet;
    }

    public void setSenderWallet(Wallet senderWallet) {
        this.senderWallet = senderWallet;
    }

    public Wallet getReceiverWallet() {
        return receiverWallet;
    }

    public void setReceiverWallet(Wallet receiverWallet) {
        this.receiverWallet = receiverWallet;
    }

    public Long getAmountInPaise() {
        return amountInPaise;
    }

    public void setAmountInPaise(Long amountInPaise) {
        this.amountInPaise = amountInPaise;
    }
    
    public Long getSenderBalanceAfterInPaise() {
        return senderBalanceAfterInPaise;
    }

    public void setSenderBalanceAfterInPaise(Long senderBalanceAfterInPaise) {
        this.senderBalanceAfterInPaise = senderBalanceAfterInPaise;
    }

    public Long getReceiverBalanceAfterInPaise() {
        return receiverBalanceAfterInPaise;
    }

    public void setReceiverBalanceAfterInPaise(Long receiverBalanceAfterInPaise) {
        this.receiverBalanceAfterInPaise = receiverBalanceAfterInPaise;
    }

    public TransactionType getTransactionType() {
        return transactionType;
    }

    public void setTransactionType(TransactionType transactionType) {
        this.transactionType = transactionType;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
