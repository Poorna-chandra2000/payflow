package com.demo.dto;

import lombok.Data;

@Data
public class TransactionRequest {
    private String receiverUpiId;
    private Double amount;
    private String note;
}
