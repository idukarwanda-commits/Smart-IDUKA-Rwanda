package IDUKA.rw.Smart.IDUKA.Service;

import IDUKA.rw.Smart.IDUKA.Model.Shop;
import IDUKA.rw.Smart.IDUKA.Repository.ShopRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Component
public class OwnerContext {

    private final ShopRepository shopRepository;

    public OwnerContext(ShopRepository shopRepository) {
        this.shopRepository = shopRepository;
    }

    public Shop currentShop() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Owner authentication is required");
        }
        return shopRepository.findByOwnerEmailIgnoreCase(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Owner shop is not configured"));
    }

    public Long currentShopId() {
        return currentShop().getId();
    }
}
