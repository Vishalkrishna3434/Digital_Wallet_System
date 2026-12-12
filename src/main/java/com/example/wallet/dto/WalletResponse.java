package com.example.wallet.dto;

import com.example.wallet.entity.WalletStatus;

import java.time.LocalDateTime;

public class WalletResponse {
    private Long id;

    private String accountNumber;

    private String username;

    private Long balanceInPaise;

    private WalletStatus status;

    private LocalDateTime createdAt;

    public WalletResponse(){

    }

    public WalletResponse(Long id,String accountNumber,String username,Long balanceInPaise,WalletStatus status,LocalDateTime createdAt){
        this.id = id;
        this.accountNumber=accountNumber;
        this.username=username;
        this.balanceInPaise = balanceInPaise;
        this.status =status;
        this.createdAt = createdAt;
    }

    public Long getId() {
      return id;
    }

    public String getAccountNumber(){
        return accountNumber;
    }

    public String getUserName(){
        return username;
    }

    public Long getBalanceInPaise(){
        return balanceInPaise;
    }

    public WalletStatus getStatus(){
        return status;
    }

    public LocalDateTime getCreatedAt(){
        return createdAt;
    }

    public void setBalanceInPaise(Long balanceInPaise){
        this.balanceInPaise = balanceInPaise;
    }
}
