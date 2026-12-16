package IDUKA.rw.Smart.IDUKA.Service;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class CustomerDataMigration implements ApplicationRunner {

    private final CustomerService customerService;

    public CustomerDataMigration(CustomerService customerService) {
        this.customerService = customerService;
    }

    @Override
    public void run(ApplicationArguments arguments) {
        customerService.linkHistoricalTransactions();
    }
}
