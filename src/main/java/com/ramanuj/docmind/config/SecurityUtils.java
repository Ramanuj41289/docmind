package com.ramanuj.docmind.config;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import com.ramanuj.docmind.entity.User;

/**
 * Shared authentication helper for extracting the authenticated {@link User}.
 */
public final class SecurityUtils {

	private SecurityUtils() {
	}

	public static User requireUser(Authentication authentication) {
		if (authentication != null && authentication.getPrincipal() instanceof User user) {
			return user;
		}
		throw new AccessDeniedException("Authenticated user is required");
	}

	public static User requireAuthenticatedUser() {
		return requireUser(SecurityContextHolder.getContext().getAuthentication());
	}
}
