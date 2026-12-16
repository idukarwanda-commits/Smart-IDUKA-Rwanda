package IDUKA.rw.Smart.IDUKA.Service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import IDUKA.rw.Smart.IDUKA.Model.CustomerLoan;
import IDUKA.rw.Smart.IDUKA.Model.Payment;
import IDUKA.rw.Smart.IDUKA.Model.Sale;
import IDUKA.rw.Smart.IDUKA.Model.Shop;
import IDUKA.rw.Smart.IDUKA.Repository.CustomerLoanRepository;
import IDUKA.rw.Smart.IDUKA.Repository.PaymentRepository;
import IDUKA.rw.Smart.IDUKA.Repository.SaleRepository;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class PaymentServiceTest {

    private final PaymentRepository paymentRepository = org.mockito.Mockito.mock(PaymentRepository.class);
    private final SaleRepository saleRepository = org.mockito.Mockito.mock(SaleRepository.class);
    private final CustomerLoanRepository loanRepository =
            org.mockito.Mockito.mock(CustomerLoanRepository.class);
    private final OwnerContext ownerContext = org.mockito.Mockito.mock(OwnerContext.class);
    private final Shop shop = org.mockito.Mockito.mock(Shop.class);
    private final PaymentService service =
            new PaymentService(paymentRepository, saleRepository, loanRepository, ownerContext);

    PaymentServiceTest() {
        when(ownerContext.currentShopId()).thenReturn(1L);
        when(ownerContext.currentShop()).thenReturn(shop);
    }

    @Test
    void recordsSalePaymentAndUpdatesSaleBalance() {
        Sale sale = new Sale();
        sale.setTotalAmount(new BigDecimal("100.00"));
        when(saleRepository.findByIdForUpdateAndShopId(4L, 1L)).thenReturn(Optional.of(sale));
        when(saleRepository.save(sale)).thenReturn(sale);

        Sale updated = service.recordSalePayment(
                4L, new BigDecimal("30.00"), "mobile_money", "ref-1", null);

        assertEquals(new BigDecimal("30.00"), updated.getAmountPaid());
        assertEquals("PARTIALLY_PAID", updated.getStatus());
        verify(paymentRepository).save(org.mockito.ArgumentMatchers.argThat(
                payment -> payment.getSale() == sale
                        && payment.getAmount().equals(new BigDecimal("30.00"))
                        && payment.getMethod().equals("MOBILE_MONEY")));
    }

    @Test
    void fullSalePaymentClearsOutstandingBalance() {
        Sale sale = new Sale();
        sale.setTotalAmount(new BigDecimal("100.00"));
        when(saleRepository.findByIdForUpdateAndShopId(4L, 1L)).thenReturn(Optional.of(sale));
        when(saleRepository.save(sale)).thenReturn(sale);

        Sale updated = service.recordSalePayment(
                4L, new BigDecimal("100.00"), "CASH", null, null);

        assertEquals(0, updated.getOutstandingBalance().signum());
        assertEquals("PAID", updated.getStatus());
    }

    @Test
    void recordsExcessSalePaymentAsInterestRevenue() {
        Sale sale = new Sale();
        sale.setTotalAmount(new BigDecimal("100.00"));
        when(saleRepository.findByIdForUpdateAndShopId(4L, 1L)).thenReturn(Optional.of(sale));
        when(saleRepository.save(sale)).thenReturn(sale);

        Sale updated = service.recordSalePayment(
                4L, new BigDecimal("125.00"), "CASH", null, null);

        assertEquals(new BigDecimal("100.00"), updated.getAmountPaid());
        assertEquals(0, updated.getOutstandingBalance().signum());
        verify(paymentRepository).save(org.mockito.ArgumentMatchers.argThat(
                payment -> payment.getSale() == sale
                        && payment.getAmount().equals(new BigDecimal("100.00"))
                        && payment.getRevenueType() == null));
        verify(paymentRepository).save(org.mockito.ArgumentMatchers.argThat(
                payment -> payment.getSale() == null
                        && payment.getLoan() == null
                        && payment.getAmount().equals(new BigDecimal("25.00"))
                        && Payment.INTEREST_REVENUE.equals(payment.getRevenueType())));
    }

    @Test
    void recordsExcessLoanPaymentAsInterestRevenue() {
        CustomerLoan loan = new CustomerLoan();
        loan.setAmount(new BigDecimal("100.00"));
        loan.setAmountPaid(new BigDecimal("25.00"));
        when(loanRepository.findByIdForUpdateAndShopId(7L, 1L)).thenReturn(Optional.of(loan));
        when(loanRepository.save(loan)).thenReturn(loan);

        CustomerLoan updated = service.recordLoanPayment(
                7L, new BigDecimal("100.00"), "CASH", null, null);

        assertEquals(new BigDecimal("100.00"), updated.getAmountPaid());
        assertEquals(0, updated.getOutstandingBalance().signum());
        verify(paymentRepository).save(org.mockito.ArgumentMatchers.argThat(
                payment -> payment.getLoan() == loan
                        && payment.getAmount().equals(new BigDecimal("75.00"))
                        && payment.getRevenueType() == null));
        verify(paymentRepository).save(org.mockito.ArgumentMatchers.argThat(
                payment -> payment.getSale() == null
                        && payment.getLoan() == null
                        && payment.getAmount().equals(new BigDecimal("25.00"))
                        && Payment.INTEREST_REVENUE.equals(payment.getRevenueType())));
    }

    @Test
    void rejectsPaymentWhenSaleHasNoOutstandingBalance() {
        Sale sale = new Sale();
        sale.setTotalAmount(new BigDecimal("100.00"));
        sale.setAmountPaid(new BigDecimal("100.00"));
        when(saleRepository.findByIdForUpdateAndShopId(4L, 1L)).thenReturn(Optional.of(sale));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.recordSalePayment(4L, new BigDecimal("25.00"), "CASH", null, null));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(paymentRepository, never()).save(org.mockito.ArgumentMatchers.any(Payment.class));
    }
}
