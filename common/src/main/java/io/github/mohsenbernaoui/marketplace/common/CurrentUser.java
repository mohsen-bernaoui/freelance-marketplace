package io.github.mohsenbernaoui.marketplace.common;

import org.springframework.security.oauth2.jwt.Jwt;

/** The signed-in person, as read from their verified token. */
public record CurrentUser(String id, String name, boolean admin) {

    public static CurrentUser of(Jwt jwt) {
        String name = jwt.getClaimAsString("name");
        if (name == null || name.isBlank()) {
            name = jwt.getClaimAsString("preferred_username");
        }
        boolean admin = SecurityConfig.realmRoles(jwt).stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
        return new CurrentUser(jwt.getSubject(), name, admin);
    }

    public boolean is(String userId) {
        return id.equals(userId);
    }
}
