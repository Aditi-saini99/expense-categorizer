package com.aditi.expense_categorizer.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class TransactionRequest {
    private String description;
    private BigDecimal amount;
}