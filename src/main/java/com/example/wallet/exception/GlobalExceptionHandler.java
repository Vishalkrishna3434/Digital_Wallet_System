package com.example.wallet.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.HashMap;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String,Object>> handleValidationExceptions(MethodArgumentNotValidException ex){
        Map<String,String> errors = new HashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(error ->
             errors.put(error.getField(),error.getDefaultMessage())
        );

        Map<String,Object> response = new LinkedHashMap<>();

        response.put("timestamp", LocalDateTime.now());
        response.put("status",HttpStatus.BAD_REQUEST.value());
        response.put("error","Validation Failed");
        response.put("messages",errors);

        return ResponseEntity.badRequest().body(response);
    }

    @ExceptionHandler(DuplicateWalletException.class)
    public ResponseEntity<Map<String,Object>> handleDuplicateWalletException(DuplicateWalletException ex){
        Map<String,Object> response= new LinkedHashMap<>();

        response.put("timestamp", LocalDateTime.now());
       response.put("status",HttpStatus.CONFLICT.value());
       response.put("error","Duplicate Wallet");
       response.put("message",ex.getMessage());

       return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    @ExceptionHandler(InsufficientBalanceException.class)
    public ResponseEntity<Map<String,Object>> handleInsufficientBalanceException(InsufficientBalanceException ex){
        Map<String,Object> response= new LinkedHashMap<>();

        response.put("timestamp", LocalDateTime.now());
        response.put("status",HttpStatus.UNPROCESSABLE_CONTENT.value());
        response.put("error","Insufficient Balance");
        response.put("message",ex.getMessage());

        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(response);
    }

    @ExceptionHandler(InvalidTransactionException.class)
    public ResponseEntity<Map<String,Object>> handleInvalidTransactionException(InvalidTransactionException ex){
        Map<String,Object> response= new LinkedHashMap<>();

        response.put("timestamp", LocalDateTime.now());
        response.put("status",HttpStatus.BAD_REQUEST.value());
        response.put("error","Invalid Transaction");
        response.put("message",ex.getMessage());

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(WalletNotFoundException.class)
    public ResponseEntity<Map<String,Object>> handleWalletNotFoundException(WalletNotFoundException ex){
        Map<String,Object> response= new LinkedHashMap<>();

        response.put("timestamp", LocalDateTime.now());
        response.put("status",HttpStatus.NOT_FOUND.value());
        response.put("error","Wallet Not Found");
        response.put("message",ex.getMessage());

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArgument(IllegalArgumentException ex) {

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("timestamp", LocalDateTime.now());
        response.put("status", HttpStatus.BAD_REQUEST.value());
        response.put("error", "Bad Request");
        response.put("message", ex.getMessage());

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }
}
