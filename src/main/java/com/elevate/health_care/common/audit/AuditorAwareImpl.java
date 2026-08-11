package com.elevate.health_care.common.audit;

import java.util.Optional;
import org.springframework.data.domain.AuditorAware;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

/**
 * Spring Data JPA {@link AuditorAware} source. Returns the authenticated actor's
 * login identifier ({@code AppUser#getUsername()}, the email) when a request is
 * authenticated, and falls back to {@code "System User"} for unauthenticated
 * writes such as self-signup, where no principal exists yet.
 *
 * <p>The principal is read through Spring Security's {@link UserDetails} contract
 * rather than the concrete {@code auth.entity.AppUser} type, keeping {@code common/}
 * free of feature-package imports ({@code CLAUDE.md} §1).
 */
@Component("auditorAwareImpl")
public class AuditorAwareImpl implements AuditorAware<String> {

    @Override
    public Optional<String> getCurrentAuditor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()
                && authentication.getPrincipal() instanceof UserDetails principal) {
            return Optional.of(principal.getUsername());
        }
        return Optional.of("System User");
    }
}
