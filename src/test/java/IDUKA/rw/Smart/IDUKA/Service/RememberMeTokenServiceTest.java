package IDUKA.rw.Smart.IDUKA.Service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import IDUKA.rw.Smart.IDUKA.Model.RememberedLogin;
import IDUKA.rw.Smart.IDUKA.Repository.RememberedLoginRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;

class RememberMeTokenServiceTest {

    private final RememberedLoginRepository repository =
            org.mockito.Mockito.mock(RememberedLoginRepository.class);
    private final UserDetailsService userDetailsService =
            org.mockito.Mockito.mock(UserDetailsService.class);
    private final RememberMeTokenService service =
            new RememberMeTokenService(repository, userDetailsService);

    @Test
    void createsHttpOnlyCookieAndStoresOnlyTokenHash() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        var authentication = UsernamePasswordAuthenticationToken.authenticated(
                "owner@example.com", null, java.util.List.of());

        service.remember(authentication, request, response);

        String cookie = response.getHeader("Set-Cookie");
        assertTrue(cookie.startsWith(RememberMeTokenService.COOKIE_NAME + "="));
        assertTrue(cookie.contains("HttpOnly"));
        assertTrue(cookie.contains("SameSite=Strict"));
        assertTrue(cookie.contains("Max-Age=2592000"));
        org.mockito.ArgumentCaptor<RememberedLogin> captor =
                org.mockito.ArgumentCaptor.forClass(RememberedLogin.class);
        verify(repository).save(captor.capture());
        assertEquals("owner@example.com", captor.getValue().getOwnerEmail());
        assertNotEquals(cookie.split(";", 2)[0].split("=", 2)[1], captor.getValue().getTokenHash());
        assertTrue(captor.getValue().getExpiresAt().isAfter(LocalDateTime.now()));
    }

    @Test
    void authenticatesAnUnexpiredRememberMeToken() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        var authentication = UsernamePasswordAuthenticationToken.authenticated(
                "owner@example.com", null, java.util.List.of());
        service.remember(authentication, request, response);
        String cookie = response.getHeader("Set-Cookie");
        String token = cookie.split(";", 2)[0].split("=", 2)[1];

        RememberedLogin login = new RememberedLogin();
        login.setOwnerEmail("owner@example.com");
        UserDetails user = User.withUsername("owner@example.com")
                .password("not-used")
                .authorities("SHOP_OWNER")
                .build();
        when(repository.findByTokenHashAndExpiresAtAfter(anyString(), any()))
                .thenReturn(Optional.of(login));
        when(userDetailsService.loadUserByUsername("owner@example.com")).thenReturn(user);

        var restored = service.authenticate(token).orElseThrow();

        assertEquals("owner@example.com", restored.getName());
        assertTrue(restored.getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals("SHOP_OWNER")));
    }
}
