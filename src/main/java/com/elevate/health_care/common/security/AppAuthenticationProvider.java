package com.elevate.health_care.common.security;

import com.elevate.health_care.common.i18n.MessageKeys;
import com.elevate.health_care.auth.repository.AuthRepository;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
class AppAuthenticationProvider implements AuthenticationProvider {
    private final MessageSource messageSource;
    private final PasswordEncoder passwordEncoder;
    private final AuthRepository repository;


    @Override
    public @Nullable Authentication authenticate(Authentication authentication) throws AuthenticationException {
        var email = authentication.getName();
        var password = authentication.getCredentials().toString();

        var user = repository.findByEmail(email.toLowerCase(Locale.ROOT)).orElseThrow(() -> new BadCredentialsException(messageSource.getMessage(MessageKeys.ERROR_USER_NOT_FOUND, null, LocaleContextHolder.getLocale())));

        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new BadCredentialsException(messageSource.getMessage(MessageKeys.ERROR_INVALID_PASSWORD, null, LocaleContextHolder.getLocale()));
        }

        return new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return authentication.isAssignableFrom(UsernamePasswordAuthenticationToken.class);
    }
}
