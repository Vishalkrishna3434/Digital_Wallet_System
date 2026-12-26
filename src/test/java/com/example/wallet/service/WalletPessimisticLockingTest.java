package com.example.wallet.service;

import com.example.wallet.dto.WalletResponse;
import com.example.wallet.entity.Wallet;
import com.example.wallet.exception.InsufficientBalanceException;
import com.example.wallet.repository.WalletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
public class WalletPessimisticLockingTest{

    @Autowired
    private WalletService walletService;

    @Autowired
    private WalletTransactionService walletTransactionService;

    @Autowired
    private WalletRepository walletRepository;

    private Long walletId;
    private final Long userId = 1L;

    @BeforeEach
    void setUp(){
        WalletResponse wallet = walletService.getWalletByUserId(userId);
        walletId = wallet.getId();

        Wallet dbWallet = walletRepository.findById(walletId)
                           .orElseThrow();

        dbWallet.setBalanceInPaise(0L);
        walletRepository.saveAndFlush(dbWallet);
    }

    @Test
    public void testPessimisticLockingOnWithdraw(){

        walletTransactionService.deposit(walletId, 100000L);

        ExecutorService executor = Executors.newFixedThreadPool(2);

        CountDownLatch latch = new CountDownLatch(1);

        Callable<String> task1 = () -> {
            latch.await();

            try {
                walletTransactionService.withdraw(walletId, 80000L);
                return "SUCCESS";
            }catch (InsufficientBalanceException e) {
                return "INSUFFICIENT_BALANCE";
            }
        };

        Callable<String> task2 = () -> {
            latch.await();

            try {
                walletTransactionService.withdraw(walletId, 30000L);
                return "SUCCESS";
            }catch (InsufficientBalanceException e) {
                return "INSUFFICIENT_BALANCE";
            }
        };

        Future<String> f1 = executor.submit(task1);
        Future<String> f2 = executor.submit(task2);
        try {
            latch.countDown();

            String result1 = f1.get(10,TimeUnit.SECONDS);
            String result2 = f2.get(10,TimeUnit.SECONDS);

            assertTrue(
                    ("SUCCESS".equals(result1) && "INSUFFICIENT_BALANCE".equals(result2)) ||
                             ("SUCCESS".equals(result2) && "INSUFFICIENT_BALANCE".equals(result1))
            );

            WalletResponse updatedWallet = walletService.getWalletByUserId(userId);
            long expectedBalance = "SUCCESS".equals(result1) ? 20000L : 70000L;
            assertEquals(expectedBalance,updatedWallet.getBalanceInPaise());

        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            executor.shutdownNow();
        }
    }
}
