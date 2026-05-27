package com.demo.service;

import com.demo.entity.Transaction;
import com.demo.entity.User;
import com.demo.repository.TransactionRepository;
import com.demo.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;

    @Transactional
    public Transaction createTransactionByUsername(String senderUsername, String receiverUpiId, Double amount, String note) {
        User sender = userRepository.findByUsername(senderUsername)
                .orElseThrow(() -> new RuntimeException("Sender not found"));
        User receiver = userRepository.findByUpiIdContaining(receiverUpiId)
                .orElseThrow(() -> new RuntimeException("Receiver not found"));

        if (sender.getBalance() < amount) {
            throw new RuntimeException("Insufficient balance");
        }

        sender.setBalance(sender.getBalance() - amount);
        receiver.setBalance(receiver.getBalance() + amount);

        userRepository.save(sender);
        userRepository.save(receiver);

        Transaction transaction = new Transaction();
        transaction.setSenderUpiId(sender.getUpiId());
        transaction.setReceiverUpiId(receiverUpiId);
        transaction.setAmount(amount);
        transaction.setNote(note);

        return transactionRepository.save(transaction);
    }
}
