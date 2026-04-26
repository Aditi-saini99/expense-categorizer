package com.aditi.expense_categorizer.dto;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class TransactionResponse {
    private Long id;
    private String description;
    private BigDecimal amount;
    private String category;
    private Double confidence;
    private LocalDateTime createdAt;
}