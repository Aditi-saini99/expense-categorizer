package com.aditi.expense_categorizer.dto;

import java.math.BigDecimal;

public interface CategorySummary {
    String getCategory();
    BigDecimal getTotal();
    Long getCount();
}