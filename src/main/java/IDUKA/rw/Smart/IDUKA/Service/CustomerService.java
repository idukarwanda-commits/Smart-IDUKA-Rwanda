package IDUKA.rw.Smart.IDUKA.Service;

import IDUKA.rw.Smart.IDUKA.Model.Customer;
import IDUKA.rw.Smart.IDUKA.Model.CustomerLoan;
import IDUKA.rw.Smart.IDUKA.Model.Sale;
import IDUKA.rw.Smart.IDUKA.Model.Shop;
import IDUKA.rw.Smart.IDUKA.Repository.CustomerLoanRepository;
import IDUKA.rw.Smart.IDUKA.Repository.CustomerRepository;
import IDUKA.rw.Smart.IDUKA.Repository.SaleRepository;
import java.text.Normalizer;
import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerService {

    private static final int MIGRATION_BATCH_SIZE = 100;

    private final CustomerRepository customerRepository;
    private final SaleRepository saleRepository;
    private final CustomerLoanRepository loanRepository;

    public CustomerService(
            CustomerRepository customerRepository,
            SaleRepository saleRepository,
            CustomerLoanRepository loanRepository) {
        this.customerRepository = customerRepository;
        this.saleRepository = saleRepository;
        this.loanRepository = loanRepository;
    }

    @Transactional
    public Customer findOrCreate(Shop shop, String name, String phone) {
        if (name == null || name.isBlank()) {
            return null;
        }

        String cleanName = name.trim().replaceAll("\\s+", " ");
        String normalizedName = normalizeName(cleanName);
        String cleanPhone = phone == null || phone.isBlank() ? null : phone.trim();
        String normalizedPhone = normalizePhone(cleanPhone);

        Customer existing;
        if (normalizedPhone == null) {
            existing = customerRepository.findFirstByShopIdAndNormalizedNameOrderByIdAsc(
                    shop.getId(), normalizedName).orElse(null);
        } else {
            existing = customerRepository.findByShopIdAndNormalizedPhone(shop.getId(), normalizedPhone)
                    .orElseGet(() -> customerRepository
                            .findFirstByShopIdAndNormalizedNameAndNormalizedPhoneIsNullOrderByIdAsc(
                                    shop.getId(), normalizedName)
                            .orElse(null));
        }
        if (existing != null) {
            existing.setName(cleanName);
            existing.setNormalizedName(normalizedName);
            if (normalizedPhone != null) {
                existing.setPhone(cleanPhone);
                existing.setNormalizedPhone(normalizedPhone);
            }
            return customerRepository.save(existing);
        }

        Customer customer = new Customer();
        customer.setShop(shop);
        customer.setName(cleanName);
        customer.setNormalizedName(normalizedName);
        customer.setPhone(cleanPhone);
        customer.setNormalizedPhone(normalizedPhone);
        return customerRepository.save(customer);
    }

    @Transactional
    public void linkHistoricalTransactions() {
        PageRequest batch = PageRequest.of(0, MIGRATION_BATCH_SIZE);
        Page<CustomerLoan> loans;
        do {
            loans = loanRepository.findUnlinkedCustomers(batch);
            for (CustomerLoan loan : loans.getContent()) {
                Customer customer = findOrCreate(loan.getShop(), loan.getCustomerName(), loan.getCustomerPhone());
                loan.setCustomer(customer);
            }
            loanRepository.saveAll(loans.getContent());
        } while (!loans.isEmpty());

        Page<Sale> sales;
        do {
            sales = saleRepository.findUnlinkedNamedCustomers(batch);
            for (Sale sale : sales.getContent()) {
                Customer customer = findOrCreate(sale.getShop(), sale.getCustomerName(), sale.getCustomerPhone());
                sale.setCustomer(customer);
            }
            saleRepository.saveAll(sales.getContent());
        } while (!sales.isEmpty());
    }

    private String normalizeName(String name) {
        return Normalizer.normalize(name, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }

    private String normalizePhone(String phone) {
        if (phone == null) {
            return null;
        }
        String digits = phone.replaceAll("\\D", "");
        return digits.isEmpty() ? null : digits;
    }
}
