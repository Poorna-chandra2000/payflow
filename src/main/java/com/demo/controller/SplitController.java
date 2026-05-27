package com.demo.controller;

import com.demo.dto.SplitRequest;
import com.demo.entity.Split;
import com.demo.service.SplitService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/splits")
@RequiredArgsConstructor
public class SplitController {

    private final SplitService splitService;

    @PostMapping("/create")
    public ResponseEntity<Split> createSplit(@RequestBody SplitRequest request) {
        String creatorUsername = SecurityContextHolder.getContext().getAuthentication().getName();
        Split split = splitService.createSplit(
                request.getGroupName(),
                request.getPaymentType(),
                request.getTotalAmount(),
                request.getSplitNumber(),
                creatorUsername,
                request.getMemberUpiIds()
        );
        return ResponseEntity.ok(split);
    }

    @PostMapping("/pay/{splitId}")
    public ResponseEntity<String> paySplit(@PathVariable Long splitId) {
        String payerUsername = SecurityContextHolder.getContext().getAuthentication().getName();
        splitService.paySplit(splitId, payerUsername);
        return ResponseEntity.ok("Payment successful");
    }


}
