package IDUKA.rw.Smart.IDUKA.Configuration;

import IDUKA.rw.Smart.IDUKA.Service.RememberMeTokenService;
import java.io.IOException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class RememberMeAuthenticationFilter extends OncePerRequestFilter {

    private final RememberMeTokenService rememberMeTokenService;

    public RememberMeAuthenticationFilter(RememberMeTokenService rememberMeTokenService) {
        this.rememberMeTokenService = rememberMeTokenService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return "/auth/login".equals(request.getServletPath());
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if (SecurityContextHolder.getContext().getAuthentication() == null) {
            String token = rememberMeTokenService.readToken(request);
            if (token != null) {
                Authentication authentication = rememberMeTokenService.authenticate(token).orElse(null);
                if (authentication == null) {
                    rememberMeTokenService.clearCookie(request, response);
                } else {
                    SecurityContext context = SecurityContextHolder.createEmptyContext();
                    context.setAuthentication(authentication);
                    SecurityContextHolder.setContext(context);
                }
            }
        }
        filterChain.doFilter(request, response);
    }
}
