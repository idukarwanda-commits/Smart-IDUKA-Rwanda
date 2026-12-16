package IDUKA.rw.Smart.IDUKA.Controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import IDUKA.rw.Smart.IDUKA.Model.Expense;
import IDUKA.rw.Smart.IDUKA.Model.Shop;
import IDUKA.rw.Smart.IDUKA.Repository.ExpenseRepository;
import IDUKA.rw.Smart.IDUKA.Service.OwnerContext;
import IDUKA.rw.Smart.IDUKA.dto.ExpenseRequest;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class ExpenseControllerTest {

    private final ExpenseRepository expenseRepository = org.mockito.Mockito.mock(ExpenseRepository.class);
    private final OwnerContext ownerContext = org.mockito.Mockito.mock(OwnerContext.class);
    private final ExpenseController controller = new ExpenseController(expenseRepository, ownerContext);

    @Test
    void createsExpenseForCurrentShop() {
        Shop shop = new Shop();
        when(ownerContext.currentShop()).thenReturn(shop);
        when(expenseRepository.save(any(Expense.class))).thenAnswer(invocation -> invocation.getArgument(0));
        ExpenseRequest request = new ExpenseRequest(
                "  Shop rent  ", "  Rent ", new BigDecimal("125000"), LocalDate.now());

        Expense saved = controller.createExpense(request);

        assertEquals(shop, saved.getShop());
        assertEquals("Shop rent", saved.getDescription());
        assertEquals("Rent", saved.getCategory());
        assertEquals(new BigDecimal("125000"), saved.getAmount());
    }

    @Test
    void rejectsFutureExpenseDates() {
        ExpenseRequest request = new ExpenseRequest(
                "Future cost", null, new BigDecimal("1000"), LocalDate.now().plusDays(1));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> controller.createExpense(request));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(expenseRepository, never()).save(any(Expense.class));
    }

    @Test
    void cannotDeleteExpenseFromAnotherShop() {
        when(ownerContext.currentShopId()).thenReturn(8L);
        when(expenseRepository.findByIdAndShopId(3L, 8L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> controller.deleteExpense(3L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(expenseRepository, never()).delete(any(Expense.class));
    }
}
