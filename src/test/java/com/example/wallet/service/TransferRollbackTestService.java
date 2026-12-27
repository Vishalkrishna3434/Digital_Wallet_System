package com.example.wallet.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TransferRollbackTestService {

    private final WalletTransactionService walletTransactionService;

    public TransferRollbackTestService(WalletTransactionService walletTransactionService){
        this.walletTransactionService = walletTransactionService;
    }

    @Transactional
    public void transferAndForceRollback(Long senderWalletId,Long receiverWalletId,Long amount){

        walletTransactionService.transfer(senderWalletId,receiverWalletId,amount);

        throw new RuntimeException("Force Rollback for testing");
    }
}
