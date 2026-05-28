package com.demo.service;

import com.demo.entity.Split;
import com.demo.entity.User;
import com.demo.repository.SplitRepository;
import com.demo.repository.UserRepository;
import com.demo.service.NotificationProducer;
import com.demo.dto.NotificationMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SplitService {

    private final SplitRepository splitRepository;
    private final UserRepository userRepository;
    private final TransactionService transactionService;
    private final NotificationProducer notificationProducer;

    @Transactional
    public Split createSplit(String groupName, String paymentType, Double totalAmount, Integer splitNumber, String creatorUsername, List<String> memberUpiIds) {
        User creator = userRepository.findByUsername(creatorUsername)
                .orElseThrow(() -> new RuntimeException("Creator not found"));

        List<User> members = memberUpiIds.stream()
                .map(upiId -> userRepository.findByUpiIdContaining(upiId)
                        .orElseThrow(() -> new RuntimeException("User not found with UPI ID: " + upiId))).collect(Collectors.toList());

        Split split = new Split();
        split.setGroupName(groupName);
        split.setPaymentType(paymentType);
        split.setTotalAmount(totalAmount);
        split.setSplitNumber(splitNumber);
        split.setCreator(creator);
        split.setCreatorUpiId(creator.getUpiId());
        split.setUsers(members);

        // Calculate individual share
        double share = totalAmount / splitNumber;
        split.setSplitAmount(share);

        Split savedSplit = splitRepository.save(split);

        // Notify all members about the split
        members.forEach(member -> {
            notificationProducer.send(member.getUsername(), new NotificationMessage(
                    creator.getUsername(),
                    "You've been added to split group: " + groupName + ". Your share: " + share
            ));
        });

        return savedSplit;
    }

    @Transactional
    public void paySplit(Long splitId, String payerUsername) {
        User payer = userRepository.findByUsername(payerUsername)
                .orElseThrow(() -> new RuntimeException("Payer not found"));

        Split split = splitRepository.findById(splitId)
                .orElseThrow(() -> new RuntimeException("Split group not found"));

        if (split.getTotalAmount() <= 0) {
            throw new RuntimeException("Split is already fully paid");
        }

        if (!split.getUsers().contains(payer)) {
            throw new RuntimeException("User is not part of this split group");
        }

        if (payer.equals(split.getCreator())) {
            throw new RuntimeException("Creator cannot pay themselves in the split");
        }

        Double share = split.getSplitAmount();

        // Create transaction to the creator
        transactionService.createTransactionByUsername(
                payerUsername,
                split.getCreator().getUpiId(),
                share,
                "Payment for split: " + split.getGroupName()
        );

        // Update paymentsDone list
        if (split.getPaymentsDone() == null) {
            split.setPaymentsDone(new java.util.ArrayList<>());
        }
        split.getPaymentsDone().add(payer.getUsername() + ":" + payer.getUpiId() + ":PAID-" + share);

        // Reduce the remaining total amount of the split
        split.setTotalAmount(split.getTotalAmount() - share);
        splitRepository.save(split);
    }
}
