package com.elevate.health_care.auth.entity;

import com.elevate.health_care.auth.enums.UserRoles;
import com.elevate.health_care.common.base.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NonNull;
import lombok.Setter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.*;
import java.util.stream.Collectors;

@Getter
@Setter
@Entity
@Table(name = "\"user\"")
public class AppUser extends BaseEntity implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "email", unique = true)
    private String email;

    @Column(name = "password")
    private String password;

    @Column(name = "name")
    private String name;

    @Column(name = "phone", unique = true)
    private String phone;

    // Fetched EAGER (deviates from CLAUDE.md's LAZY-by-default guidance): roles back
    // getAuthorities(), read by Spring Security's filter chain outside any @Transactional
    // boundary, so a LAZY collection would risk a LazyInitializationException there.
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false)
    private Set<UserRoles> roles;

    @NonNull
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        // ROLE_-prefixed so method-level hasRole('DOCTOR') / hasRole('PATIENT') checks
        // (CLAUDE.md §11) match — Spring Security's hasRole() prepends the ROLE_ prefix.
        return roles.stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.name()))
                .collect(Collectors.toList());
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return UserDetails.super.isAccountNonExpired();
    }

    @Override
    public boolean isAccountNonLocked() {
        return UserDetails.super.isAccountNonLocked();
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return UserDetails.super.isCredentialsNonExpired();
    }

    @Override
    public boolean isEnabled() {
        return UserDetails.super.isEnabled();
    }
}
