package IDUKA.rw.Smart.IDUKA.Service;

import IDUKA.rw.Smart.IDUKA.Model.RememberedLogin;
import IDUKA.rw.Smart.IDUKA.Repository.RememberedLoginRepository;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.WebUtils;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Service
public class RememberMeTokenService {

    public static final String COOKIE_NAME = "iduka-remember";
    private static final Duration TOKEN_LIFETIME = Duration.ofDays(30);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final RememberedLoginRepository rememberedLoginRepository;
    private final UserDetailsService userDetailsService;

    public RememberMeTokenService(
            RememberedLoginRepository rememberedLoginRepository,
            UserDetailsService userDetailsService) {
        this.rememberedLoginRepository = rememberedLoginRepository;
        this.userDetailsService = userDetailsService;
    }

    @Transactional
    public void remember(Authentication authentication, HttpServletRequest request, HttpServletResponse response) {
        revokeCurrentToken(request);

        LocalDateTime now = LocalDateTime.now();
        rememberedLoginRepository.deleteByExpiresAtBefore(now);
        byte[] tokenBytes = new byte[32];
        SECURE_RANDOM.nextBytes(tokenBytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
        RememberedLogin rememberedLogin = new RememberedLogin();
        rememberedLogin.setTokenHash(hashToken(token));
        rememberedLogin.setOwnerEmail(authentication.getName());
        rememberedLogin.setExpiresAt(now.plus(TOKEN_LIFETIME));
        rememberedLoginRepository.save(rememberedLogin);
        writeCookie(token, TOKEN_LIFETIME, request, response);
    }

    @Transactional
    public Optional<Authentication> authenticate(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        String tokenHash = hashToken(token);
        Optional<RememberedLogin> login = rememberedLoginRepository.findByTokenHashAndExpiresAtAfter(
                tokenHash, LocalDateTime.now());
        if (login.isEmpty()) {
            return Optional.empty();
        }
        try {
            UserDetails user = userDetailsService.loadUserByUsername(login.get().getOwnerEmail());
            return Optional.of(UsernamePasswordAuthenticationToken.authenticated(
                    user, null, user.getAuthorities()));
        } catch (UsernameNotFoundException exception) {
            rememberedLoginRepository.delete(login.get());
            return Optional.empty();
        }
    }

    @Transactional
    public void logout(HttpServletRequest request, HttpServletResponse response) {
        revokeCurrentToken(request);
        writeCookie("", Duration.ZERO, request, response);
    }

    public String readToken(HttpServletRequest request) {
        Cookie cookie = WebUtils.getCookie(request, COOKIE_NAME);
        return cookie == null ? null : cookie.getValue();
    }

    public void clearCookie(HttpServletRequest request, HttpServletResponse response) {
        writeCookie("", Duration.ZERO, request, response);
    }

    private void revokeCurrentToken(HttpServletRequest request) {
        String token = readToken(request);
        if (token != null && !token.isBlank()) {
            rememberedLoginRepository.deleteByTokenHash(hashToken(token));
        }
    }

    private void writeCookie(
            String token, Duration maxAge, HttpServletRequest request, HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(COOKIE_NAME, token)
                .httpOnly(true)
                .secure(request.isSecure() || "https".equalsIgnoreCase(request.getHeader("X-Forwarded-Proto")))
                .sameSite("Strict")
                .path("/")
                .maxAge(maxAge)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private String hashToken(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }
}
