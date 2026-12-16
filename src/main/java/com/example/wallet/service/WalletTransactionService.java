package com.example.wallet.service;

import com.example.wallet.dto.TransactionResponse;
import com.example.wallet.entity.Transaction;
import com.example.wallet.entity.TransactionType;
import com.example.wallet.entity.Wallet;
import com.example.wallet.entity.WalletStatus;
import com.example.wallet.exception.InsufficientBalanceException;
import com.example.wallet.exception.InvalidTransactionException;
import com.example.wallet.repository.TransactionRepository;
import com.example.wallet.repository.WalletRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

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
        long newBalance;

        Optional<Wallet> walletById = walletRepository.findById(walletId);

        if(walletById.isEmpty()){
            throw new InvalidTransactionException("Wallet is not present");
        }
        Wallet wallet = walletById.get();

        if(wallet.getStatus()!= WalletStatus.ACTIVE){
            throw new InvalidTransactionException("Wallet should be active");
        }

        try {
            newBalance = Math.addExact(wallet.getBalanceInPaise(), amountInPaise);
        }catch(ArithmeticException e) {
            throw new InvalidTransactionException("Deposit amount exceeds maximum wallet balance");
        }

        wallet.setBalanceInPaise(newBalance);

        Transaction transaction = new Transaction(null,wallet,amountInPaise,null,newBalance, TransactionType.DEPOSIT);
        Transaction savedTransaction = transactionRepository.save(transaction);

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
        long newBalance;

        Optional<Wallet> walletById = walletRepository.findById(walletId);

        if(walletById.isEmpty()){
            throw new InvalidTransactionException("Wallet is not present");
        }
        Wallet wallet = walletById.get();

        if(wallet.getStatus()!= WalletStatus.ACTIVE){
            throw new InvalidTransactionException("Wallet should be active");
        }
        if(wallet.getBalanceInPaise() < amountInPaise){
            throw new InsufficientBalanceException("Insufficient wallet balance");
        }
        newBalance = wallet.getBalanceInPaise()-amountInPaise;
        wallet.setBalanceInPaise(newBalance);

        Transaction transaction = new Transaction(wallet,null,amountInPaise,newBalance,null, TransactionType.WITHDRAWAL);
        Transaction savedTransaction = transactionRepository.save(transaction);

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

        Optional<Wallet> senderWalletById = walletRepository.findById(senderWalletId);
        Optional<Wallet> receiverWalletById = walletRepository.findById(receiverWalletId);

        if(senderWalletById.isEmpty()){
            throw new InvalidTransactionException("Sender Wallet is not present");
        }

        if(receiverWalletById.isEmpty()){
            throw new InvalidTransactionException("Receiver Wallet is not present");
        }

        Wallet senderWallet = senderWalletById.get();
        Wallet receiverWallet = receiverWalletById.get();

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
