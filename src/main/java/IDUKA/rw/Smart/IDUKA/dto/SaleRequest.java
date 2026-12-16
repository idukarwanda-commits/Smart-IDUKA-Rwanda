package IDUKA.rw.Smart.IDUKA.dto;

import java.util.List;

public record SaleRequest(String customerName, String customerPhone, List<SaleItemRequest> items) {

    public SaleRequest(String customerName, List<SaleItemRequest> items) {
        this(customerName, null, items);
    }
}
