package com.example.wallet.service;

import com.example.wallet.dto.TransactionResponse;
import com.example.wallet.dto.WalletResponse;
import com.example.wallet.entity.*;
import com.example.wallet.exception.DuplicateWalletException;
import com.example.wallet.exception.InsufficientBalanceException;
import com.example.wallet.exception.InvalidTransactionException;
import com.example.wallet.exception.WalletNotFoundException;
import com.example.wallet.repository.UserRepository;
import com.example.wallet.repository.TransactionRepository;
import com.example.wallet.repository.WalletRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.Optional;

@Service
public class WalletService {
    private final WalletRepository walletRepository;
    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;

    private final SecureRandom random=new SecureRandom();

    public WalletService(WalletRepository walletRepository,UserRepository userRepository,TransactionRepository transactionRepository){
        this.walletRepository=walletRepository;
        this.userRepository=userRepository;
        this.transactionRepository=transactionRepository;
    }

    private String generateRandomNumber(){
        StringBuilder accountNumber=new StringBuilder(12);

        accountNumber.append(random.nextInt(9)+1);
        for(int i=1;i<=11;i++){
            accountNumber.append(random.nextInt(10));
        }
        return accountNumber.toString();
    }

    private Wallet findWalletByUserId(Long userId){
        if(userId==null){
            throw new InvalidTransactionException("UserId should not be null");
        }

        return walletRepository.findByUser_Id(userId)
                .orElseThrow(()->new WalletNotFoundException("Wallet not found"));
    }

    public WalletResponse createWallet(Long userId){
        if(userId==null){
            throw new InvalidTransactionException("UserId should not be null");
        }
        Optional<User> user= userRepository.findById(userId);
        if(user.isEmpty()){
            throw new IllegalArgumentException("User not found");
        }
        //check if user already has a wallet
        Optional<Wallet> userWallet= walletRepository.findByUser_Id(userId);
        if(userWallet.isPresent()){
            throw  new DuplicateWalletException("User already has a Wallet");
        }
        //generate the accountNumber until unique number is generated
        String accountNumber;
        do {
            accountNumber = generateRandomNumber();
        }while(walletRepository.existsByAccountNumber(accountNumber));
        //generate wallet
        Wallet wallet = new Wallet(accountNumber,user.get());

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
        Wallet reterivedWallet = findWalletByUserId(userId);

        return new WalletResponse(
                reterivedWallet.getId(),
                reterivedWallet.getAccountNumber(),
                reterivedWallet.getUser().getUsername(),
                reterivedWallet.getBalanceInPaise(),
                reterivedWallet.getStatus(),
                reterivedWallet.getCreatedAt()
        );
    }

    @Transactional
    public TransactionResponse deposit(Long userId,Long amountInPaise){
        if(userId==null){
            throw new InvalidTransactionException("UserId should not be null");
        }
        if(amountInPaise == null || amountInPaise <= 0){
            throw new InvalidTransactionException("Amount must be positive");
        }

        Wallet wallet = findWalletByUserId(userId);

        long newBalance;

        if(wallet.getStatus()!= WalletStatus.ACTIVE){
            throw new InvalidTransactionException("Wallet should be active");
        }

        try {
            newBalance = Math.addExact(wallet.getBalanceInPaise(), amountInPaise);
        }catch(ArithmeticException e) {
            throw new InvalidTransactionException("Deposit amount exceeds maximum wallet balance");
        }

        wallet.setBalanceInPaise(newBalance);

        Transaction transaction = new Transaction(null,wallet,amountInPaise, TransactionType.DEPOSIT);
        Transaction savedTransaction = transactionRepository.save(transaction);

        Wallet savedWallet = walletRepository.save(wallet);

        return new TransactionResponse(
                savedTransaction.getId(),
                null,
                savedWallet.getAccountNumber(),
                savedTransaction.getAmountInPaise(),
                TransactionType.DEPOSIT,
                savedTransaction.getCreatedAt()
        );
    }

    @Transactional
    public TransactionResponse withdraw(Long userId,Long amountInPaise){
        if(userId==null){
            throw new InvalidTransactionException("UserId should not be null");
        }
        if(amountInPaise == null || amountInPaise <=0 ){
            throw new InvalidTransactionException("Amount must be positive");
        }

        Wallet wallet = findWalletByUserId(userId);

        if(wallet.getStatus()!= WalletStatus.ACTIVE){
            throw new InvalidTransactionException("Wallet should be active");
        }

        long newBalance;
        if(wallet.getBalanceInPaise() < amountInPaise){
            throw new InsufficientBalanceException("Insufficient wallet balance");
        }
        newBalance = wallet.getBalanceInPaise()-amountInPaise;
        wallet.setBalanceInPaise(newBalance);

        Transaction transaction = new Transaction(wallet,null,amountInPaise, TransactionType.WITHDRAWAL);
        Transaction savedTransaction = transactionRepository.save(transaction);

        Wallet savedWallet = walletRepository.save(wallet);

        return new TransactionResponse(
                savedTransaction.getId(),
                savedWallet.getAccountNumber(),
                null,
                savedTransaction.getAmountInPaise(),
                TransactionType.WITHDRAWAL,
                savedTransaction.getCreatedAt()
        );
    }

    @Transactional
    public TransactionResponse transfer(Long senderId,Long receiverId,Long amountInPaise){
        if(senderId ==null || receiverId ==null){
            throw new InvalidTransactionException("Ids should not be null");
        }
        if(amountInPaise == null || amountInPaise <=0){
            throw new InvalidTransactionException("Amount must be positive");
        }

        if (senderId.equals(receiverId)) {
            throw new InvalidTransactionException("Cannot transfer to the same wallet");
        }

        Wallet senderWallet = findWalletByUserId(senderId);
        Wallet receiverWallet = findWalletByUserId(receiverId);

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

        Transaction transaction = new Transaction(senderWallet,receiverWallet,amountInPaise, TransactionType.TRANSFER);
        Transaction savedTransaction = transactionRepository.save(transaction);

        Wallet savedSenderWallet = walletRepository.save(senderWallet);
        Wallet savedReceiverWallet = walletRepository.save(receiverWallet);

        return new TransactionResponse(
                savedTransaction.getId(),
                savedSenderWallet.getAccountNumber(),
                savedReceiverWallet.getAccountNumber(),
                savedTransaction.getAmountInPaise(),
                TransactionType.TRANSFER,
                savedTransaction.getCreatedAt()
        );
    }

    public Page<TransactionResponse> getTransactionHistory(Long userId, Pageable pageable){
        if(userId==null){
            throw new InvalidTransactionException("UserId should not be null");
        }
        if (pageable == null) {
            throw new IllegalArgumentException("Pageable should not be null");
        }

        Wallet wallet = findWalletByUserId(userId);
        Long walletId = wallet.getId();

        Page<Transaction> transactions = transactionRepository.findBySenderWallet_IdOrReceiverWallet_IdOrderByCreatedAtDesc
                (walletId,walletId,pageable);

        return transactions.map(transaction -> new TransactionResponse(transaction.getId(),
                transaction.getSenderWallet()!=null ? transaction.getSenderWallet().getAccountNumber():null,
                transaction.getReceiverWallet()!=null ? transaction.getReceiverWallet().getAccountNumber():null,
                transaction.getAmountInPaise(),
                transaction.getTransactionType(),
                transaction.getCreatedAt()
            )
        );
    }
}
