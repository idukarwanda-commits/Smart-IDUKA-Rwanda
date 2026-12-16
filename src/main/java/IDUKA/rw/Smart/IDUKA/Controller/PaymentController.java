package IDUKA.rw.Smart.IDUKA.Controller;

import IDUKA.rw.Smart.IDUKA.Model.Payment;
import IDUKA.rw.Smart.IDUKA.Repository.PaymentRepository;
import IDUKA.rw.Smart.IDUKA.Service.OwnerContext;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/payments")
public class PaymentController {

    private final PaymentRepository paymentRepository;
    private final OwnerContext ownerContext;

    public PaymentController(PaymentRepository paymentRepository, OwnerContext ownerContext) {
        this.paymentRepository = paymentRepository;
        this.ownerContext = ownerContext;
    }

    @GetMapping
    public Page<Payment> getPayments(
            @RequestParam(required = false) Long loanId,
            @RequestParam(required = false) Long saleId,
            Pageable pageable) {
        if (loanId != null && saleId != null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Filter payments by either loanId or saleId, not both");
        }
        if (loanId != null) {
            return paymentRepository.findByLoanIdAndShopIdOrderByPaidAtDesc(
                    loanId, ownerContext.currentShopId(), pageable);
        }
        if (saleId != null) {
            return paymentRepository.findBySaleIdAndShopIdOrderByPaidAtDesc(
                    saleId, ownerContext.currentShopId(), pageable);
        }
        return paymentRepository.findAllByShopIdOrderByPaidAtDesc(ownerContext.currentShopId(), pageable);
    }

    @GetMapping("/{id}")
    public Payment getPayment(@PathVariable Long id) {
        return paymentRepository.findByIdAndShopId(id, ownerContext.currentShopId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));
    }
}
