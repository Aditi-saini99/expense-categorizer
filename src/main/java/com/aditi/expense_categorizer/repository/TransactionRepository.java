package com.aditi.expense_categorizer.repository;

import com.aditi.expense_categorizer.dto.CategorySummary;
import com.aditi.expense_categorizer.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    @Query("""
            SELECT t.category AS category,
                   SUM(t.amount) AS total,
                   COUNT(t) AS count
            FROM Transaction t
            WHERE YEAR(t.createdAt) = :year
              AND MONTH(t.createdAt) = :month
            GROUP BY t.category
            """)
    List<CategorySummary> getMonthlySummary(@Param("year") int year,
                                            @Param("month") int month);
}