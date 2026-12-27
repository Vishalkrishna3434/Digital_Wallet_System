package com.example.wallet.service;

import com.example.wallet.entity.Wallet;
import com.example.wallet.repository.WalletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import com.example.wallet.repository.TransactionRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Import(TransferRollbackTestService.class)
public class WalletTransferRollbackTest {

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private TransferRollbackTestService transferRollbackTestService;

    Long senderId;
    Long receiverId;

    @BeforeEach
    void setUp(){
        senderId = 1L;
        receiverId = 2L;

        Wallet senderWallet = walletRepository.findByUser_Id(senderId)
                              .orElseThrow();
        Wallet receiverWallet = walletRepository.findByUser_Id(receiverId)
                               .orElseThrow();

        senderWallet.setBalanceInPaise(100000L);
        receiverWallet.setBalanceInPaise(20000L);

        walletRepository.saveAndFlush(senderWallet);
        walletRepository.saveAndFlush(receiverWallet);
    }

    @Test
    void transferShouldRollbackWhenExceptionOccurs(){

        long transactionBeforeCount = transactionRepository.count();

        Wallet senderWallet = walletRepository.findByUser_Id(senderId)
                               .orElseThrow();
        Wallet receiverWallet = walletRepository.findByUser_Id(receiverId)
                                .orElseThrow();

        Long senderWalletId = senderWallet.getId();
        Long receiverWalletId = receiverWallet.getId();

        RuntimeException exception = assertThrows(RuntimeException.class,()->{
            transferRollbackTestService.transferAndForceRollback(senderWalletId,receiverWalletId,50000L);
        });

        assertEquals("Force Rollback for testing",exception.getMessage());

        Wallet senderUpdatedWallet = walletRepository.findByUser_Id(senderId)
                                      .orElseThrow();
        Wallet receiverUpdatedWallet = walletRepository.findByUser_Id(receiverId)
                                        .orElseThrow();

        assertEquals(100000L,senderUpdatedWallet.getBalanceInPaise());
        assertEquals(20000L,receiverUpdatedWallet.getBalanceInPaise());


        long transactionAfterCount = transactionRepository.count();

        assertEquals(transactionBeforeCount,transactionAfterCount);
    }
}
