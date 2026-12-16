package IDUKA.rw.Smart.IDUKA.Configuration;

import IDUKA.rw.Smart.IDUKA.Repository.OwnerAccountRepository;
import IDUKA.rw.Smart.IDUKA.Service.RememberMeTokenService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;

@Configuration
public class SecurityConfiguration {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(OwnerAccountRepository ownerRepository) {
        return email -> ownerRepository.findByEmailIgnoreCase(email)
                .map(owner -> User.withUsername(owner.getEmail())
                        .password(owner.getPasswordHash())
                        .authorities("SHOP_OWNER")
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("Owner account not found"));
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, RememberMeTokenService rememberMeTokenService)
            throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.POST, "/auth/register").permitAll()
                        .anyRequest().authenticated())
                .httpBasic(Customizer.withDefaults())
                .addFilterBefore(
                        new RememberMeAuthenticationFilter(rememberMeTokenService), BasicAuthenticationFilter.class)
                .build();
    }
}
