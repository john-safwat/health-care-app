package com.elevate.health_care.common.config;

import com.elevate.health_care.common.security.JWTAuthFilter;
import com.elevate.health_care.common.security.SecurityConstants;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.password.CompromisedPasswordChecker;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.password.HaveIBeenPwnedRestApiPasswordChecker;

/**
 * Spring Security configuration wiring the project's stateless JWT authentication.
 * {@link JWTAuthFilter} runs ahead of {@link UsernamePasswordAuthenticationFilter} to
 * resolve a Bearer token into an authenticated principal; every request other than
 * {@link SecurityConstants#publicApis()} requires that authentication ({@code CLAUDE.md} §11).
 *
 * <p>CSRF is disabled because the authentication posture is stateless JWT (Bearer
 * tokens, no session cookies). If a future feature needs cookie-based session auth,
 * re-evaluate per {@code CLAUDE.md} §11.
 *
 * <p>{@link EnableMethodSecurity} turns on {@code @PreAuthorize}/{@code @PostAuthorize} on
 * controller and service methods (CLAUDE.md §11) — without it those annotations are silently
 * not enforced.
 */
@Configuration
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final SecurityConstants securityConstants;
    private final JWTAuthFilter jwtAuthFilter;
    private final com.elevate.health_care.common.security.RestAuthenticationEntryPoint restAuthenticationEntryPoint;
    private final com.elevate.health_care.common.security.RestAccessDeniedHandler restAccessDeniedHandler;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(restAuthenticationEntryPoint)
                        .accessDeniedHandler(restAccessDeniedHandler)
                )
                .authorizeHttpRequests(request -> request
                        .requestMatchers(securityConstants.publicApis()).permitAll()
                        .requestMatchers(org.springframework.http.HttpMethod.GET,
                                "/v1/clinics/*",
                                "/v1/clinics/*/doctors",
                                "/v1/specialties",
                                "/v1/specialties/*",
                                "/v1/availability/**",
                                "/v1/search/**",
                                "/v1/reviews/**").permitAll()
                        .anyRequest().authenticated()
                )
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }


    @Bean
    AuthenticationManager authenticationManager(AuthenticationProvider authenticationProvider) {
        return new ProviderManager(authenticationProvider);
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CompromisedPasswordChecker passwordChecker() {
        return new HaveIBeenPwnedRestApiPasswordChecker();
    }
}
