package com.booklify.util;

import com.booklify.domain.Admin;
import com.booklify.domain.User;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

// Ownership checks against the user JwtAuthFilter put in the security context.
public class AuthUtil {

    // The logged-in Admin or RegularUser, or null when anonymous.
    public static User currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getPrincipal() instanceof User caller ? caller : null;
    }

    public static boolean isAdmin() {
        return currentUser() instanceof Admin;
    }

    // True when the caller is an admin, or is the user with this id.
    public static boolean canAccess(Long userId) {
        User caller = currentUser();
        if (caller == null) {
            return false;
        }
        return caller instanceof Admin || (userId != null && userId.equals(caller.getId()));
    }

    public static boolean canAccess(User owner) {
        return canAccess(owner == null ? null : owner.getId());
    }
}
