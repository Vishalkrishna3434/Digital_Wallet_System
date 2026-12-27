package com.example.wallet.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class RedisLockingServiceTest {

    @Autowired
    private LockingService lockingService;

    // TEST 1: Same wallet cannot acquire two locks

    @Test
    void shouldRejectSecondLockForSameWallet(){
        Long walletId = 101L;
        String token1 = lockingService.lockWallet(walletId);
        assertNotNull(token1);

        String token2 = lockingService.lockWallet(walletId);
        assertNull(token2);

        boolean unlocked = lockingService.unlockWallet(walletId, token1);

        assertTrue(unlocked);

        String token3 = lockingService.lockWallet(walletId);
        assertNotNull(token3);

        assertTrue(lockingService.unlockWallet(walletId, token3));
    }

    // TEST 2: Different wallets can acquire locks independently

    @Test
    void shouldAllowLocksForDifferentWallets(){
        Long walletId1 = 101L;
        Long walletId2 = 102L;

        String token1 = lockingService.lockWallet(walletId1);
        String token2 = lockingService.lockWallet(walletId2);

        assertNotNull(token1);
        assertNotNull(token2);

        assertTrue(lockingService.unlockWallet(walletId1, token1));
        assertTrue(lockingService.unlockWallet(walletId2, token2));
    }

    // TEST 3: Wrong token cannot release another owner's lock
    @Test
    void shouldNotReleaseLockWithWrongToken(){
        Long walletId = 101L;

        String correctToken = lockingService.lockWallet(walletId);
        assertNotNull(correctToken);

        String wrongToken  = "invalid-token";

        boolean unlocked = lockingService.unlockWallet(walletId,wrongToken );
        assertFalse(unlocked);

        String secondToken = lockingService.lockWallet(walletId);
        assertNull(secondToken);

        assertTrue(lockingService.unlockWallet(walletId,correctToken));

       String thirdToken = lockingService.lockWallet(walletId);

       assertNotNull(thirdToken);

       assertTrue(lockingService.unlockWallet(walletId,thirdToken));
    }
}