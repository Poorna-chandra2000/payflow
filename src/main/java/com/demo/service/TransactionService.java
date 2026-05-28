package com.demo.service;

import com.demo.entity.Transaction;
import com.demo.entity.User;
import com.demo.repository.TransactionRepository;
import com.demo.repository.UserRepository;
import com.demo.dto.NotificationMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;
    private final NotificationProducer notificationProducer;

    @Transactional
    @CacheEvict(value = "transactions", allEntries = true)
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

        Transaction savedTransaction = transactionRepository.save(transaction);

        // Notify receiver
        notificationProducer.send(receiver.getUsername(), new NotificationMessage(
                sender.getUsername(),
                "Received " + amount + " from " + sender.getUsername() + ". Note: " + note
        ));

        return savedTransaction;
    }

    @Cacheable(value = "transactions", key = "#username")
    public List<Transaction> getTransactionsByUsername(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));
        String upiId = user.getUpiId();
        return transactionRepository.findBySenderUpiIdOrReceiverUpiId(upiId, upiId);
    }
}
