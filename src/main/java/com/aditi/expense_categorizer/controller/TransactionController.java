package com.aditi.expense_categorizer.controller;

import com.aditi.expense_categorizer.dto.CategorySummary;
import com.aditi.expense_categorizer.dto.TransactionRequest;
import com.aditi.expense_categorizer.dto.TransactionResponse;
import com.aditi.expense_categorizer.entity.Transaction;
import com.aditi.expense_categorizer.repository.TransactionRepository;
import com.aditi.expense_categorizer.service.CategorizationService;
import com.aditi.expense_categorizer.service.CategorizationService.CategoryResult;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionRepository repository;
    private final CategorizationService categorizationService;

    @PostMapping
    public ResponseEntity<TransactionResponse> create(@RequestBody TransactionRequest request) {
        CategoryResult result = categorizationService.categorize(request.getDescription());

        Transaction transaction = Transaction.builder()
                .description(request.getDescription())
                .amount(request.getAmount())
                .category(result.category())
                .confidence(result.confidence())
                .build();

        Transaction saved = repository.save(transaction);
        return ResponseEntity.ok(toResponse(saved));
    }

    @GetMapping
    public ResponseEntity<List<TransactionResponse>> listAll() {
        List<TransactionResponse> list = repository.findAll().stream()
                .map(this::toResponse)
                .toList();
        return ResponseEntity.ok(list);
    }

    @GetMapping("/summary")
    public ResponseEntity<List<CategorySummary>> summary(@RequestParam String month) {
        YearMonth ym = YearMonth.parse(month);
        List<CategorySummary> summaries = repository.getMonthlySummary(
                ym.getYear(), ym.getMonthValue());
        return ResponseEntity.ok(summaries);
    }

    private TransactionResponse toResponse(Transaction t) {
        return TransactionResponse.builder()
                .id(t.getId())
                .description(t.getDescription())
                .amount(t.getAmount())
                .category(t.getCategory().name())
                .confidence(t.getConfidence())
                .createdAt(t.getCreatedAt())
                .build();
    }
}