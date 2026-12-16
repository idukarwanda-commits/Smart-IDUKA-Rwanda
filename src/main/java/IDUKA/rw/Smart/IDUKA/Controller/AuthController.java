package IDUKA.rw.Smart.IDUKA.Controller;

import IDUKA.rw.Smart.IDUKA.Service.OwnerAccountService;
import IDUKA.rw.Smart.IDUKA.Service.RememberMeTokenService;
import IDUKA.rw.Smart.IDUKA.dto.OwnerProfileUpdateRequest;
import IDUKA.rw.Smart.IDUKA.dto.OwnerRegistrationRequest;
import IDUKA.rw.Smart.IDUKA.dto.ShopResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final OwnerAccountService ownerAccountService;
    private final RememberMeTokenService rememberMeTokenService;

    public AuthController(
            OwnerAccountService ownerAccountService,
            RememberMeTokenService rememberMeTokenService) {
        this.ownerAccountService = ownerAccountService;
        this.rememberMeTokenService = rememberMeTokenService;
    }

    @PostMapping("/register")
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.CREATED)
    public ShopResponse register(@RequestBody OwnerRegistrationRequest request) {
        return ownerAccountService.register(request);
    }

    @GetMapping("/me")
    public ShopResponse getCurrentOwner(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Owner authentication is required");
        }
        return ownerAccountService.getShopProfile(authentication.getName());
    }

    @PutMapping("/me")
    public ShopResponse updateCurrentOwner(
            Authentication authentication,
            @RequestBody OwnerProfileUpdateRequest request) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Owner authentication is required");
        }
        return ownerAccountService.updateOwnerProfile(authentication.getName(), request);
    }

    @PostMapping("/login")
    public ShopResponse login(
            Authentication authentication,
            @RequestParam(defaultValue = "false") boolean rememberMe,
            HttpServletRequest request,
            HttpServletResponse response) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Owner authentication is required");
        }
        if (rememberMe) {
            rememberMeTokenService.remember(authentication, request, response);
        } else {
            rememberMeTokenService.logout(request, response);
        }
        return ownerAccountService.getShopProfile(authentication.getName());
    }

    @PostMapping("/logout")
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpServletRequest request, HttpServletResponse response) {
        rememberMeTokenService.logout(request, response);
    }
}
