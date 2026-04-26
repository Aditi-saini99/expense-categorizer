package com.aditi.expense_categorizer.controller;

import com.aditi.expense_categorizer.dto.CategorySummary;
import com.aditi.expense_categorizer.dto.TransactionRequest;
import com.aditi.expense_categorizer.dto.TransactionResponse;
import com.aditi.expense_categorizer.entity.Transaction;
import com.aditi.expense_categorizer.repository.TransactionRepository;
import com.aditi.expense_categorizer.service.CategorizationService;
import com.aditi.expense_categorizer.service.CategorizationService.CategoryResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

@Controller
@RequiredArgsConstructor
public class ExpenseWebController {

    private final TransactionRepository repository;
    private final CategorizationService categorizationService;

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("currentPage", "home");
        model.addAttribute("transactionRequest", new TransactionRequest());

        List<TransactionResponse> transactions = repository.findAll().stream()
                .map(this::toResponse)
                .toList();
        model.addAttribute("transactions", transactions);

        return "index";
    }

    @PostMapping("/")
    public String addExpense(@ModelAttribute TransactionRequest request,
                             RedirectAttributes redirectAttributes) {
        try {
            CategoryResult result = categorizationService.categorize(request.getDescription());

            Transaction transaction = Transaction.builder()
                    .description(request.getDescription())
                    .amount(request.getAmount())
                    .category(result.category())
                    .confidence(result.confidence())
                    .build();

            repository.save(transaction);
            redirectAttributes.addFlashAttribute("success",
                    "Expense added! Categorized as " + result.category().name()
                            + " (confidence: " + Math.round(result.confidence() * 100) + "%)");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error",
                    "Failed to add expense: " + e.getMessage());
        }

        return "redirect:/";
    }

    @GetMapping("/summary")
    public String summary(@RequestParam(required = false) String month, Model model) {
        model.addAttribute("currentPage", "summary");

        YearMonth ym = (month != null && !month.isBlank())
                ? YearMonth.parse(month)
                : YearMonth.now();

        List<CategorySummary> summaries = repository.getMonthlySummary(
                ym.getYear(), ym.getMonthValue());

        BigDecimal grandTotal = summaries.stream()
                .map(CategorySummary::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long totalCount = summaries.stream()
                .mapToLong(CategorySummary::getCount)
                .sum();

        model.addAttribute("summaries", summaries);
        model.addAttribute("selectedMonth", ym.toString());
        model.addAttribute("grandTotal", grandTotal);
        model.addAttribute("totalCount", totalCount);

        return "summary";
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
