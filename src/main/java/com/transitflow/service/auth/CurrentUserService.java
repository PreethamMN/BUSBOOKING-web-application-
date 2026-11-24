package com.transitflow.service.auth;

import com.transitflow.domain.enums.Role;
import com.transitflow.domain.model.User;
import com.transitflow.exception.AccessDeniedToResourceException;
import com.transitflow.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Helper service to retrieve the authenticated user domain entity from Spring Security context.
 */
@Service
public class CurrentUserService {

    private final UserRepository userRepository;

    public CurrentUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public Optional<User> getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return Optional.empty();
        }
        return userRepository.findByEmail(auth.getName());
    }

    public User getRequiredCurrentUser() {
        return getCurrentUser()
                .orElseThrow(() -> new AccessDeniedToResourceException("User is not authenticated"));
    }

    public Long getRequiredCurrentUserId() {
        return getRequiredCurrentUser().getId();
    }

    public boolean hasRole(Role role) {
        return getCurrentUser()
                .map(user -> user.getRole() == role)
                .orElse(false);
    }
}
