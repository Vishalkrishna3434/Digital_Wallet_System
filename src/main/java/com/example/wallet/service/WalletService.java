package com.example.wallet.service;

import com.example.wallet.dto.TransactionResponse;
import com.example.wallet.dto.WalletResponse;
import com.example.wallet.entity.*;
import com.example.wallet.exception.DuplicateWalletException;
import com.example.wallet.exception.InvalidTransactionException;
import com.example.wallet.exception.WalletNotFoundException;
import com.example.wallet.repository.UserRepository;
import com.example.wallet.repository.TransactionRepository;
import com.example.wallet.repository.WalletRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;

@Service
public class WalletService {
    private final WalletRepository walletRepository;
    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final LockingService lockingService;
    private final WalletTransactionService walletTransactionService;

    private final SecureRandom random=new SecureRandom();

    public WalletService(WalletRepository walletRepository,UserRepository userRepository,TransactionRepository transactionRepository,LockingService lockingService,WalletTransactionService walletTransactionService){
        this.walletRepository=walletRepository;
        this.userRepository=userRepository;
        this.transactionRepository=transactionRepository;
        this.lockingService = lockingService;
        this.walletTransactionService = walletTransactionService;
    }

    private String generateRandomNumber(){
        StringBuilder accountNumber=new StringBuilder(12);

        accountNumber.append(random.nextInt(9)+1);
        for(int i=1;i<=11;i++){
            accountNumber.append(random.nextInt(10));
        }
        return accountNumber.toString();
    }

    private Wallet findWalletByUserId(Long userId,String errorMessage){
        if(userId==null){
            throw new InvalidTransactionException("UserId should not be null");
        }

        return walletRepository.findByUser_Id(userId)
                .orElseThrow(()->new WalletNotFoundException(errorMessage));
    }

    public WalletResponse createWallet(Long userId){
        if(userId==null){
            throw new InvalidTransactionException("UserId should not be null");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(()->new IllegalArgumentException("User not found"));
        //check if user already has a wallet
        if(walletRepository.findByUser_Id(userId).isPresent()) {
            throw new DuplicateWalletException("User already has a Wallet");
        }//generate the accountNumber until unique number is generated
        String accountNumber;
        do {
            accountNumber = generateRandomNumber();
        }while(walletRepository.existsByAccountNumber(accountNumber));
        //generate wallet
        Wallet wallet = new Wallet(accountNumber,user);

        Wallet savedWallet = walletRepository.save(wallet);

        return new WalletResponse(
                savedWallet.getId(),
                savedWallet.getAccountNumber(),
                savedWallet.getUser().getUsername(),
                savedWallet.getBalanceInPaise(),
                savedWallet.getStatus(),
                savedWallet.getCreatedAt()
        );
    }

    public WalletResponse getWalletByUserId(Long userId){
        Wallet reterivedWallet = findWalletByUserId(userId,"Wallet Not Found");

        return new WalletResponse(
                reterivedWallet.getId(),
                reterivedWallet.getAccountNumber(),
                reterivedWallet.getUser().getUsername(),
                reterivedWallet.getBalanceInPaise(),
                reterivedWallet.getStatus(),
                reterivedWallet.getCreatedAt()
        );
    }

    public TransactionResponse acquireLockAndDeposit(Long userId,Long amountInPaise){
        if(userId==null){
            throw new InvalidTransactionException("UserId should not be null");
        }
        if(amountInPaise == null || amountInPaise <= 0){
            throw new InvalidTransactionException("Amount must be positive");
        }

        Wallet wallet = findWalletByUserId(userId,"Wallet not found");

        String token = lockingService.lockWallet(wallet.getId());
        if(token==null){
            throw new IllegalStateException("Wallet is currently locked. Try again.");
        }

        try{
            return walletTransactionService.deposit(wallet.getId(),amountInPaise);
        }finally {
         lockingService.unlockWallet(wallet.getId(),token);
        }
    }

    public TransactionResponse acquireLockAndWithdraw(Long userId,Long amountInPaise){
        if(userId==null){
            throw new InvalidTransactionException("UserId should not be null");
        }
        if(amountInPaise == null || amountInPaise <=0 ){
            throw new InvalidTransactionException("Amount must be positive");
        }

        Wallet wallet = findWalletByUserId(userId,"Wallet Not Found");

        String token = lockingService.lockWallet(wallet.getId());
        if(token==null){
            throw new IllegalStateException("Wallet is currently locked. Try again.");
        }

        try{
            return walletTransactionService.withdraw(wallet.getId(),amountInPaise);
        }finally {
            lockingService.unlockWallet(wallet.getId(),token);
        }
    }
    
    public TransactionResponse acquireLockAndTransfer(Long senderId,Long receiverId,Long amountInPaise){
        if(senderId ==null || receiverId ==null){
            throw new InvalidTransactionException("Ids should not be null");
        }
        if(amountInPaise == null || amountInPaise <=0){
            throw new InvalidTransactionException("Amount must be positive");
        }

        if (senderId.equals(receiverId)) {
            throw new InvalidTransactionException("Cannot transfer to the same wallet");   
        }

        Wallet senderWallet = findWalletByUserId(senderId,"Sender Wallet Not Found");
        Wallet receiverWallet = findWalletByUserId(receiverId,"Receiver Wallet Not Found");

        Long firstWalletId = Math.min(senderWallet.getId(), receiverWallet.getId());
        Long secondWalletId = Math.max(senderWallet.getId(), receiverWallet.getId());

        String firstToken = null;
        String secondToken = null;

        try {
            firstToken = lockingService.lockWallet(firstWalletId);
            if (firstToken == null) {
                throw new IllegalStateException("Wallet is currently locked. Try again.");
            }

            secondToken = lockingService.lockWallet(secondWalletId);
            if (secondToken == null) {
                throw new IllegalStateException("Wallet is currently locked. Try again.");
            }

            return walletTransactionService.transfer(senderWallet.getId(), receiverWallet.getId(), amountInPaise);
        } finally {
            if (firstToken != null) {
                lockingService.unlockWallet(firstWalletId, firstToken);
            }
            if (secondToken != null) {
                lockingService.unlockWallet(secondWalletId, secondToken);
            }
        }
    }

    public Page<TransactionResponse> getTransactionHistory(Long userId, Pageable pageable){
        if(userId==null){
            throw new InvalidTransactionException("UserId should not be null");
        }
        if (pageable == null) {
            throw new IllegalArgumentException("Pageable should not be null");
        }

        Wallet wallet = findWalletByUserId(userId,"Wallet Not Found");
        Long walletId = wallet.getId();

        Page<Transaction> transactions = transactionRepository.findBySenderWallet_IdOrReceiverWallet_IdOrderByCreatedAtDesc
                (walletId,walletId,pageable);

        return transactions.map(transaction -> {
            Long balanceAfter = (transaction.getSenderWallet()!=null && transaction.getSenderWallet().getId().equals(walletId))
                    ? transaction.getSenderBalanceAfterInPaise()
                    : transaction.getReceiverBalanceAfterInPaise();

            return new TransactionResponse(transaction.getId(),
                    transaction.getSenderWallet() != null ? transaction.getSenderWallet().getAccountNumber() : null,
                    transaction.getReceiverWallet() != null ? transaction.getReceiverWallet().getAccountNumber() : null,
                    transaction.getAmountInPaise(),
                    balanceAfter,
                    transaction.getTransactionType(),
                    transaction.getCreatedAt()
            );
        });
    }
}
