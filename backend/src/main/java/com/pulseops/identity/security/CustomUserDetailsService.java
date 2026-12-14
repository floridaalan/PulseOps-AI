package com.pulseops.identity.security;

import com.pulseops.identity.domain.User;
import com.pulseops.identity.repository.UserRepository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Loads PulseOps users for Spring Security authentication and JWT verification.
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findByEmailIgnoreCase(email.trim())
            .orElseThrow(() -> new UsernameNotFoundException("User not found."));
        return new UserPrincipal(user);
    }

    @Transactional(readOnly = true)
    public Optional<UserPrincipal> findActivePrincipalById(UUID userId) {
        return userRepository.findById(userId)
            .map(UserPrincipal::new)
            .filter(UserPrincipal::isEnabled);
    }
}
