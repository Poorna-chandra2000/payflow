package com.demo.dto;

import lombok.Data;

import java.util.List;

@Data
public class SplitRequest {
    private String groupName;
    private String paymentType;
    private Double totalAmount;
    private Integer splitNumber;
    private List<String> memberUpiIds;
}