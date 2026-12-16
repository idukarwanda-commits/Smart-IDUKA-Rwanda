package IDUKA.rw.Smart.IDUKA.Controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import IDUKA.rw.Smart.IDUKA.Model.Customer;
import IDUKA.rw.Smart.IDUKA.Repository.CustomerRepository;
import IDUKA.rw.Smart.IDUKA.Service.OwnerContext;
import IDUKA.rw.Smart.IDUKA.dto.CreditLimitRequest;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class CustomerControllerTest {

    private final CustomerRepository customerRepository = org.mockito.Mockito.mock(CustomerRepository.class);
    private final OwnerContext ownerContext = org.mockito.Mockito.mock(OwnerContext.class);
    private final CustomerController controller = new CustomerController(customerRepository, ownerContext);

    @Test
    void savesOrClearsCreditLimitOnlyForCurrentShopCustomer() {
        Customer customer = new Customer();
        when(ownerContext.currentShopId()).thenReturn(12L);
        when(customerRepository.findByIdAndShopId(4L, 12L)).thenReturn(Optional.of(customer));

        controller.updateCreditLimit(4L, new CreditLimitRequest(new BigDecimal("25000")));
        assertEquals(new BigDecimal("25000"), customer.getCreditLimit());

        controller.updateCreditLimit(4L, new CreditLimitRequest(null));
        assertNull(customer.getCreditLimit());
        verify(customerRepository, org.mockito.Mockito.times(2)).save(customer);
    }

    @Test
    void rejectsNegativeCreditLimit() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.updateCreditLimit(4L, new CreditLimitRequest(new BigDecimal("-1"))));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }
}
