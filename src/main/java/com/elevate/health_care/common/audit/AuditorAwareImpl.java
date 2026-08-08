package com.elevate.health_care.common.audit;

import java.util.Optional;
import org.springframework.data.domain.AuditorAware;
import org.springframework.stereotype.Component;

/**
 * Spring Data JPA {@link AuditorAware} source. Currently returns a fixed
 * placeholder until {@code auth} lands; once it does, read the principal from
 * {@code SecurityContextHolder} here (see {@code docs/04-security.md}).
 */
@Component("auditorAwareImpl")
public class AuditorAwareImpl implements AuditorAware<String> {
    @Override
    public Optional<String> getCurrentAuditor() {
        return Optional.of("System User");
    }
}
