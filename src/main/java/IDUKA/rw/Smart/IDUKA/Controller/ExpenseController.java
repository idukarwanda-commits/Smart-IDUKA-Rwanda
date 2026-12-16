package IDUKA.rw.Smart.IDUKA.Controller;

import IDUKA.rw.Smart.IDUKA.Model.Expense;
import IDUKA.rw.Smart.IDUKA.Repository.ExpenseRepository;
import IDUKA.rw.Smart.IDUKA.Service.OwnerContext;
import IDUKA.rw.Smart.IDUKA.dto.ExpenseRequest;
import java.time.LocalDate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/expenses")
public class ExpenseController {

    private final ExpenseRepository expenseRepository;
    private final OwnerContext ownerContext;

    public ExpenseController(ExpenseRepository expenseRepository, OwnerContext ownerContext) {
        this.expenseRepository = expenseRepository;
        this.ownerContext = ownerContext;
    }

    @GetMapping
    public Page<Expense> getExpenses(Pageable pageable) {
        return expenseRepository.findAllByShopIdOrderByIncurredOnDesc(ownerContext.currentShopId(), pageable);
    }

    @PostMapping
    @Transactional
    public Expense createExpense(@RequestBody ExpenseRequest request) {
        validate(request);
        Expense expense = new Expense();
        expense.setShop(ownerContext.currentShop());
        expense.setDescription(request.description().trim());
        expense.setCategory(trimToNull(request.category()));
        expense.setAmount(request.amount());
        expense.setIncurredOn(request.incurredOn());
        return expenseRepository.save(expense);
    }

    @DeleteMapping("/{id}")
    @Transactional
    public void deleteExpense(@PathVariable Long id) {
        Expense expense = expenseRepository.findByIdAndShopId(id, ownerContext.currentShopId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Expense not found"));
        expenseRepository.delete(expense);
    }

    private void validate(ExpenseRequest request) {
        if (request == null || request.description() == null || request.description().isBlank()
                || request.description().trim().length() > 180) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Expense description is required and must be at most 180 characters");
        }
        if (request.category() != null && request.category().trim().length() > 80) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Expense category must be at most 80 characters");
        }
        if (request.amount() == null || request.amount().signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Expense amount must be greater than zero");
        }
        if (request.incurredOn() == null || request.incurredOn().isAfter(LocalDate.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Expense date is required and cannot be in the future");
        }
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
