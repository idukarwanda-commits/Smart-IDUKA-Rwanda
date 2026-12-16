package IDUKA.rw.Smart.IDUKA.Service;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import IDUKA.rw.Smart.IDUKA.Model.Customer;
import IDUKA.rw.Smart.IDUKA.Model.Shop;
import IDUKA.rw.Smart.IDUKA.Repository.CustomerLoanRepository;
import IDUKA.rw.Smart.IDUKA.Repository.CustomerRepository;
import IDUKA.rw.Smart.IDUKA.Repository.SaleRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class CustomerServiceTest {

    private final CustomerRepository customerRepository = org.mockito.Mockito.mock(CustomerRepository.class);
    private final SaleRepository saleRepository = org.mockito.Mockito.mock(SaleRepository.class);
    private final CustomerLoanRepository loanRepository = org.mockito.Mockito.mock(CustomerLoanRepository.class);
    private final CustomerService customerService =
            new CustomerService(customerRepository, saleRepository, loanRepository);
    private final Shop shop = org.mockito.Mockito.mock(Shop.class);

    @Test
    void reusesCustomerByNormalizedNameWhenPhoneIsMissing() {
        Customer existing = new Customer();
        when(shop.getId()).thenReturn(1L);
        when(customerRepository.findFirstByShopIdAndNormalizedNameOrderByIdAsc(1L, "elise mukamana"))
                .thenReturn(Optional.of(existing));
        when(customerRepository.save(existing)).thenReturn(existing);

        Customer result = customerService.findOrCreate(shop, "  Élise   Mukamana ", null);

        assertSame(existing, result);
        verify(customerRepository).findFirstByShopIdAndNormalizedNameOrderByIdAsc(1L, "elise mukamana");
        verify(customerRepository).save(existing);
        verifyNoMoreInteractions(customerRepository);
    }

    @Test
    void upgradesMatchingNameOnlyCustomerWithPhoneInsteadOfDuplicating() {
        Customer existing = new Customer();
        when(shop.getId()).thenReturn(1L);
        when(customerRepository.findByShopIdAndNormalizedPhone(1L, "250788123456"))
                .thenReturn(Optional.empty());
        when(customerRepository.findFirstByShopIdAndNormalizedNameAndNormalizedPhoneIsNullOrderByIdAsc(
                1L, "jean uwase"))
                .thenReturn(Optional.of(existing));
        when(customerRepository.save(existing)).thenReturn(existing);

        Customer result = customerService.findOrCreate(shop, "Jean Uwase", "+250 788 123 456");

        assertSame(existing, result);
        verify(customerRepository).findByShopIdAndNormalizedPhone(1L, "250788123456");
        verify(customerRepository).findFirstByShopIdAndNormalizedNameAndNormalizedPhoneIsNullOrderByIdAsc(
                1L, "jean uwase");
        verify(customerRepository).save(existing);
        verifyNoMoreInteractions(customerRepository);
    }
}
