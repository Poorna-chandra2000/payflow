package com.demo.controller;

import com.demo.entity.Transaction;
import com.demo.service.TransactionService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;

    @PostMapping("/send")
    public ResponseEntity<Transaction> sendMoney(@RequestBody TransactionRequest request) {
        String senderUsername = SecurityContextHolder.getContext().getAuthentication().getName();
        Transaction transaction = transactionService.createTransactionByUsername(
                senderUsername,
                request.getReceiverUpiId(),
                request.getAmount(),
                request.getNote()
        );
        return ResponseEntity.ok(transaction);
    }

    @Data
    public static class TransactionRequest {
        private String receiverUpiId;
        private Double amount;
        private String note;
    }
}
