package com.booklify.util;

import com.booklify.domain.Admin;
import com.booklify.domain.User;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

// Ownership checks against the user JwtAuthFilter put in the security context.
public class AuthUtil {

    // True when the caller is an admin, or is the user with this id.
    public static boolean canAccess(Long userId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof User caller)) {
            return false;
        }
        return caller instanceof Admin || (userId != null && userId.equals(caller.getId()));
    }

    public static boolean canAccess(User owner) {
        return canAccess(owner == null ? null : owner.getId());
    }
}
