package com.hirecentive.user.service;

import com.hirecentive.user.entity.User;
import com.hirecentive.user.entity.UserStatus;
import com.hirecentive.user.repository.UserRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User.UserBuilder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import com.hirecentive.organization.policy.OrganizationAccessPolicy;
import org.springframework.transaction.annotation.Transactional;
import com.hirecentive.common.util.EmailNormalizer;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;
    private final OrganizationAccessPolicy organizationAccessPolicy;

    public CustomUserDetailsService(UserRepository userRepository, OrganizationAccessPolicy organizationAccessPolicy) {
        this.userRepository = userRepository;
        this.organizationAccessPolicy = organizationAccessPolicy;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {

        String normalizedEmail = EmailNormalizer.normalize(username);

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "User not found with email: " + normalizedEmail
                ));

        if (user.getOrganization() != null) {
            organizationAccessPolicy.validateLoginAccess(
                    user.getOrganization().getStatus()
            );
        }

        String authority = "ROLE_" + user.getRole().name();

        SimpleGrantedAuthority grantedAuthority =
                new SimpleGrantedAuthority(authority);

        boolean disabled = user.getStatus() == UserStatus.INACTIVE;
        boolean accountLocked = user.getStatus() == UserStatus.LOCKED;

        UserBuilder userBuilder = org.springframework.security.core.userdetails.User
                .withUsername(user.getEmail())
                .password(user.getPasswordHash())
                .authorities(grantedAuthority)
                .disabled(disabled)
                .accountLocked(accountLocked);

        return userBuilder.build();
    }
}
