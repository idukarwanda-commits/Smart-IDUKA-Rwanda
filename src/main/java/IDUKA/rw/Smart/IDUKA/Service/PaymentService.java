package IDUKA.rw.Smart.IDUKA.Service;

import IDUKA.rw.Smart.IDUKA.Model.CustomerLoan;
import IDUKA.rw.Smart.IDUKA.Model.Payment;
import IDUKA.rw.Smart.IDUKA.Model.Sale;
import IDUKA.rw.Smart.IDUKA.Repository.CustomerLoanRepository;
import IDUKA.rw.Smart.IDUKA.Repository.PaymentRepository;
import IDUKA.rw.Smart.IDUKA.Repository.SaleRepository;
import java.math.BigDecimal;
import java.util.Locale;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PaymentService {

    private static final Set<String> PAYMENT_METHODS =
            Set.of("CASH", "CARD", "MOBILE_MONEY", "BANK_TRANSFER", "OTHER");

    private final PaymentRepository paymentRepository;
    private final SaleRepository saleRepository;
    private final CustomerLoanRepository loanRepository;
    private final OwnerContext ownerContext;

    public PaymentService(
            PaymentRepository paymentRepository,
            SaleRepository saleRepository,
            CustomerLoanRepository loanRepository,
            OwnerContext ownerContext) {
        this.paymentRepository = paymentRepository;
        this.saleRepository = saleRepository;
        this.loanRepository = loanRepository;
        this.ownerContext = ownerContext;
    }

    @Transactional
    public Sale recordSalePayment(
            Long saleId, BigDecimal amount, String method, String reference, String notes) {
        validateAmount(amount);
        Sale sale = saleRepository.findByIdForUpdateAndShopId(saleId, ownerContext.currentShopId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sale not found"));
        BigDecimal outstandingBalance = sale.getOutstandingBalance();
        if (outstandingBalance.signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sale has no outstanding balance");
        }

        BigDecimal appliedAmount = recordPayments(
                amount, outstandingBalance, method, reference, notes, sale, null);
        sale.setAmountPaid(sale.getAmountPaid().add(appliedAmount));
        return saleRepository.save(sale);
    }

    @Transactional
    public CustomerLoan recordLoanPayment(
            Long loanId, BigDecimal amount, String method, String reference, String notes) {
        validateAmount(amount);
        CustomerLoan loan = loanRepository.findByIdForUpdateAndShopId(loanId, ownerContext.currentShopId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer loan not found"));
        BigDecimal outstandingBalance = loan.getOutstandingBalance();
        if (outstandingBalance.signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Customer loan has no outstanding balance");
        }

        BigDecimal appliedAmount = recordPayments(
                amount, outstandingBalance, method, reference, notes, null, loan);
        loan.setAmountPaid(loan.getAmountPaid().add(appliedAmount));
        return loanRepository.save(loan);
    }

    private BigDecimal recordPayments(
            BigDecimal amount,
            BigDecimal outstandingBalance,
            String method,
            String reference,
            String notes,
            Sale sale,
            CustomerLoan loan) {
        BigDecimal appliedAmount = amount.min(outstandingBalance);
        Payment payment = createPayment(appliedAmount, method, reference, notes);
        payment.setSale(sale);
        payment.setLoan(loan);
        payment.setShop(ownerContext.currentShop());
        paymentRepository.save(payment);

        BigDecimal excessAmount = amount.subtract(appliedAmount);
        if (excessAmount.signum() > 0) {
            Payment interestRevenue = createPayment(excessAmount, method, reference, notes);
            interestRevenue.setRevenueType(Payment.INTEREST_REVENUE);
            interestRevenue.setShop(ownerContext.currentShop());
            paymentRepository.save(interestRevenue);
        }
        return appliedAmount;
    }

    private Payment createPayment(BigDecimal amount, String method, String reference, String notes) {
        String normalizedMethod = method == null || method.isBlank()
                ? "CASH" : method.trim().toUpperCase(Locale.ROOT);
        if (!PAYMENT_METHODS.contains(normalizedMethod)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Payment method must be CASH, CARD, MOBILE_MONEY, BANK_TRANSFER, or OTHER");
        }

        Payment payment = new Payment();
        payment.setAmount(amount);
        payment.setMethod(normalizedMethod);
        payment.setReference(trimToNull(reference));
        payment.setNotes(trimToNull(notes));
        return payment;
    }

    private void validateAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment amount must be greater than zero");
        }
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
