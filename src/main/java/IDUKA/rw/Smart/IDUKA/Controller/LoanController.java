package IDUKA.rw.Smart.IDUKA.Controller;

import IDUKA.rw.Smart.IDUKA.Model.CustomerLoan;
import IDUKA.rw.Smart.IDUKA.Repository.CustomerLoanRepository;
import IDUKA.rw.Smart.IDUKA.Repository.PaymentRepository;
import IDUKA.rw.Smart.IDUKA.Service.OwnerContext;
import IDUKA.rw.Smart.IDUKA.Service.CustomerService;
import IDUKA.rw.Smart.IDUKA.Service.PaymentService;
import IDUKA.rw.Smart.IDUKA.dto.LoanPaymentRequest;
import IDUKA.rw.Smart.IDUKA.dto.LoanRequest;
import java.math.BigDecimal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/loans")
public class LoanController {

    private final CustomerLoanRepository loanRepository;
    private final PaymentRepository paymentRepository;
    private final PaymentService paymentService;
    private final OwnerContext ownerContext;
    private final CustomerService customerService;

    public LoanController(
            CustomerLoanRepository loanRepository,
            PaymentRepository paymentRepository,
            PaymentService paymentService,
            OwnerContext ownerContext,
            CustomerService customerService) {
        this.loanRepository = loanRepository;
        this.paymentRepository = paymentRepository;
        this.paymentService = paymentService;
        this.ownerContext = ownerContext;
        this.customerService = customerService;
    }

    @GetMapping
    public Page<CustomerLoan> getLoans(Pageable pageable) {
        return loanRepository.findAllByShopIdOrderByCreatedAtDesc(ownerContext.currentShopId(), pageable);
    }

    @GetMapping("/{id}")
    public CustomerLoan getLoan(@PathVariable Long id) {
        return findLoan(id);
    }

    @PostMapping
    @Transactional
    public CustomerLoan createLoan(@RequestBody LoanRequest request) {
        validateLoan(request);
        CustomerLoan loan = new CustomerLoan();
        loan.setShop(ownerContext.currentShop());
        applyRequest(loan, request);
        loan.setAmountPaid(BigDecimal.ZERO);
        return loanRepository.save(loan);
    }

    @PutMapping("/{id}")
    @Transactional
    public CustomerLoan updateLoan(@PathVariable Long id, @RequestBody LoanRequest request) {
        validateLoan(request);
        CustomerLoan loan = loanRepository.findByIdForUpdateAndShopId(id, ownerContext.currentShopId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer loan not found"));
        if (request.amount().compareTo(loan.getAmountPaid()) < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Loan amount cannot be less than payments already received");
        }
        applyRequest(loan, request);
        return loanRepository.save(loan);
    }

    @PostMapping("/{id}/payments")
    public CustomerLoan recordPayment(@PathVariable Long id, @RequestBody LoanPaymentRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment details are required");
        }
        return paymentService.recordLoanPayment(
                id, request.amount(), request.method(), request.reference(), request.notes());
    }

    @DeleteMapping("/{id}")
    @Transactional
    public void deleteLoan(@PathVariable Long id) {
        CustomerLoan loan = findLoan(id);
        if (loan.getAmountPaid().signum() > 0
                || paymentRepository.existsByLoanIdAndShopId(id, ownerContext.currentShopId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Loans with payment history cannot be deleted");
        }
        loanRepository.delete(loan);
    }

    private CustomerLoan findLoan(Long id) {
        return loanRepository.findByIdAndShopId(id, ownerContext.currentShopId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer loan not found"));
    }

    private void validateLoan(LoanRequest request) {
        if (request == null || request.customerName() == null || request.customerName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Customer name is required");
        }
        if (request.amount() == null || request.amount().signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Loan amount must be greater than zero");
        }
    }

    private void applyRequest(CustomerLoan loan, LoanRequest request) {
        loan.setCustomerName(request.customerName().trim());
        loan.setCustomerPhone(request.customerPhone() == null || request.customerPhone().isBlank()
                ? null : request.customerPhone().trim());
        loan.setCustomer(customerService.findOrCreate(
                ownerContext.currentShop(), request.customerName(), request.customerPhone()));
        loan.setAmount(request.amount());
        loan.setDueDate(request.dueDate());
        loan.setNotes(request.notes() == null || request.notes().isBlank() ? null : request.notes().trim());
    }
}
