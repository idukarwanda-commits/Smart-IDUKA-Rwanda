package IDUKA.rw.Smart.IDUKA.Controller;

import IDUKA.rw.Smart.IDUKA.Repository.CustomerRepository;
import IDUKA.rw.Smart.IDUKA.Service.OwnerContext;
import IDUKA.rw.Smart.IDUKA.dto.CreditLimitRequest;
import IDUKA.rw.Smart.IDUKA.dto.CustomerSummary;
import java.math.BigDecimal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/customers")
public class CustomerController {

    private final CustomerRepository customerRepository;
    private final OwnerContext ownerContext;

    public CustomerController(CustomerRepository customerRepository, OwnerContext ownerContext) {
        this.customerRepository = customerRepository;
        this.ownerContext = ownerContext;
    }

    @GetMapping
    public Page<CustomerSummary> getCustomers(Pageable pageable) {
        return customerRepository.findSummariesByShopId(ownerContext.currentShopId(), pageable);
    }

    @PutMapping("/{id}/credit-limit")
    @Transactional
    public void updateCreditLimit(@PathVariable Long id, @RequestBody CreditLimitRequest request) {
        if (request == null || request.creditLimit() != null
                && request.creditLimit().compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Credit limit must be zero or greater");
        }
        var customer = customerRepository.findByIdAndShopId(id, ownerContext.currentShopId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found"));
        customer.setCreditLimit(request.creditLimit());
        customerRepository.save(customer);
    }
}
