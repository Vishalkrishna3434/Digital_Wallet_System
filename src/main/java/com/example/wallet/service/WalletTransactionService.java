package com.example.wallet.service;

import com.example.wallet.dto.TransactionResponse;
import com.example.wallet.entity.Transaction;
import com.example.wallet.entity.TransactionType;
import com.example.wallet.entity.Wallet;
import com.example.wallet.entity.WalletStatus;
import com.example.wallet.exception.InsufficientBalanceException;
import com.example.wallet.exception.InvalidTransactionException;
import com.example.wallet.exception.WalletNotFoundException;
import com.example.wallet.repository.TransactionRepository;
import com.example.wallet.repository.WalletRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WalletTransactionService {

    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;

    public WalletTransactionService(WalletRepository walletRepository,TransactionRepository transactionRepository){
        this.walletRepository=walletRepository;
        this.transactionRepository=transactionRepository;
    }

    @Transactional
    public TransactionResponse deposit(Long walletId,Long amountInPaise){

        if (amountInPaise == null || amountInPaise <= 0) {
            throw new InvalidTransactionException("Amount must be positive");
        }

        Wallet wallet = walletRepository.findByIdForUpdate(walletId)
                .orElseThrow(()->new WalletNotFoundException("Wallet is not present"));

        if(wallet.getStatus()!= WalletStatus.ACTIVE){
            throw new InvalidTransactionException("Wallet should be active");
        }

        long newBalance;
        try {
            newBalance = Math.addExact(wallet.getBalanceInPaise(), amountInPaise);
        }catch(ArithmeticException e) {
            throw new InvalidTransactionException("Deposit amount exceeds maximum wallet balance");
        }

        wallet.setBalanceInPaise(newBalance);

        Transaction transaction = new Transaction(null,wallet,amountInPaise,null,newBalance, TransactionType.DEPOSIT);
        Transaction savedTransaction = transactionRepository.save(transaction);

        // Optional: JPA dirty checking automatically persists managed entities when @Transactional commits
        Wallet savedWallet = walletRepository.save(wallet);

        return new TransactionResponse(
                savedTransaction.getId(),
                null,
                savedWallet.getAccountNumber(),
                savedTransaction.getAmountInPaise(),
                savedWallet.getBalanceInPaise(),
                TransactionType.DEPOSIT,
                savedTransaction.getCreatedAt()
        );
    }

    @Transactional
    public TransactionResponse withdraw(Long walletId,Long amountInPaise){

        if (amountInPaise == null || amountInPaise <= 0) {
            throw new InvalidTransactionException("Amount must be positive");
        }

        Wallet wallet = walletRepository.findByIdForUpdate(walletId)
                .orElseThrow(()->new WalletNotFoundException("Wallet is not present"));

        if(wallet.getStatus()!= WalletStatus.ACTIVE){
            throw new InvalidTransactionException("Wallet should be active");
        }
        if(wallet.getBalanceInPaise() < amountInPaise){
            throw new InsufficientBalanceException("Insufficient wallet balance");
        }

        long newBalance = wallet.getBalanceInPaise()-amountInPaise;
        wallet.setBalanceInPaise(newBalance);

        Transaction transaction = new Transaction(wallet,null,amountInPaise,newBalance,null, TransactionType.WITHDRAWAL);
        Transaction savedTransaction = transactionRepository.save(transaction);
        // Optional: JPA dirty checking automatically persists managed entities when @Transactional commits
        Wallet savedWallet = walletRepository.save(wallet);

        return new TransactionResponse(
                savedTransaction.getId(),
                savedWallet.getAccountNumber(),
                null,
                savedTransaction.getAmountInPaise(),
                savedWallet.getBalanceInPaise(),
                TransactionType.WITHDRAWAL,
                savedTransaction.getCreatedAt()
        );
    }

    @Transactional
    public TransactionResponse transfer(Long senderWalletId, Long receiverWalletId, Long amountInPaise){

        if (senderWalletId == null || receiverWalletId == null || senderWalletId.equals(receiverWalletId)) {
            throw new InvalidTransactionException("Invalid sender or receiver wallet ID");
        }

        if (amountInPaise == null || amountInPaise <= 0) {
            throw new InvalidTransactionException("Amount must be positive");
        }

        Long firstWalletId = Math.min(senderWalletId,receiverWalletId);
        Long secondWalletId = Math.max(senderWalletId,receiverWalletId);

        Wallet firstWallet = walletRepository.findByIdForUpdate(firstWalletId)
                .orElseThrow(()->new WalletNotFoundException("Wallet Not Found"));

        Wallet secondWallet = walletRepository.findByIdForUpdate(secondWalletId)
                .orElseThrow(()->new WalletNotFoundException("Wallet Not Found"));

        Wallet senderWallet = firstWallet.getId().equals(senderWalletId) ? firstWallet : secondWallet;
        Wallet receiverWallet = secondWallet.getId().equals(receiverWalletId) ? secondWallet : firstWallet;

        if(senderWallet.getStatus() != WalletStatus.ACTIVE){
            throw new InvalidTransactionException("Sender Wallet should be active");
        }

        if(receiverWallet.getStatus() != WalletStatus.ACTIVE){
            throw new InvalidTransactionException("Receiver Wallet should be active");
        }

        if(senderWallet.getBalanceInPaise() < amountInPaise){
            throw new InsufficientBalanceException("Insufficient Balance for Transfer");
        }

        long senderNewBalance = senderWallet.getBalanceInPaise() - amountInPaise;

        long receiverNewBalance;
        try{
            receiverNewBalance = Math.addExact(receiverWallet.getBalanceInPaise(), amountInPaise);
        }catch(ArithmeticException e){
            throw new InvalidTransactionException("Receiver balance overflow");
        }

        senderWallet.setBalanceInPaise(senderNewBalance);
        receiverWallet.setBalanceInPaise(receiverNewBalance);

        Transaction transaction = new Transaction(senderWallet,receiverWallet,amountInPaise,senderNewBalance,receiverNewBalance, TransactionType.TRANSFER);
        Transaction savedTransaction = transactionRepository.save(transaction);

        // Optional: JPA dirty checking automatically persists managed entities when @Transactional commits
        Wallet savedSenderWallet = walletRepository.save(senderWallet);
        Wallet savedReceiverWallet = walletRepository.save(receiverWallet);

        return new TransactionResponse(
                savedTransaction.getId(),
                savedSenderWallet.getAccountNumber(),
                savedReceiverWallet.getAccountNumber(),
                savedTransaction.getAmountInPaise(),
                savedSenderWallet.getBalanceInPaise(),
                TransactionType.TRANSFER,
                savedTransaction.getCreatedAt()
        );
    }
}
