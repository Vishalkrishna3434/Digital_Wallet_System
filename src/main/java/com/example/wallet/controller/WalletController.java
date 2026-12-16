package com.example.wallet.controller;

import com.example.wallet.dto.TransactionResponse;
import com.example.wallet.dto.WalletResponse;
import com.example.wallet.service.WalletService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/wallet")
public class WalletController {
    private final WalletService walletService;

    public WalletController(WalletService walletService){
        this.walletService = walletService;
    }

    private Long convertToPaise(Long amountInRupees){
        if(amountInRupees==null || amountInRupees<=0){
            throw new IllegalArgumentException("Amount must be positive");
        }

        try{
           return Math.multiplyExact(amountInRupees,100L);
        }catch(ArithmeticException e){
            throw new IllegalArgumentException("Amount exceeds maximum limit");
        }

    }

    @GetMapping("/{userId}")
    public WalletResponse getWallet(@PathVariable Long userId){
       return walletService.getWalletByUserId(userId);
    }

    @PostMapping
    public WalletResponse postWallet(@RequestParam  Long userId){
      return walletService.createWallet(userId);
    }

    @PostMapping("/deposit")
    public TransactionResponse depositAmount(@RequestParam Long userId,@RequestParam Long amountInRupees){
        return walletService.acquireLockAndDeposit(userId,convertToPaise(amountInRupees));
    }

    @PostMapping("/withdraw")
    public TransactionResponse withdrawAmount(@RequestParam Long userId, @RequestParam Long amountInRupees){
        return walletService.acquireLockAndWithdraw(userId,convertToPaise(amountInRupees));
    }

    @PostMapping("/transfer")
    public TransactionResponse transferAmount(@RequestParam Long senderId,@RequestParam Long receiverId,@RequestParam Long amountInRupees){
        return walletService.acquireLockAndTransfer(senderId,receiverId,convertToPaise(amountInRupees));
    }

    @GetMapping("/transactions")
    public Page<TransactionResponse> getTransactions(@RequestParam  Long userId, Pageable pageable){
        return walletService.getTransactionHistory(userId,pageable);
    }
}
