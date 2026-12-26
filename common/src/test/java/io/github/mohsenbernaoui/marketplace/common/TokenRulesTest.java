package io.github.mohsenbernaoui.marketplace.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

class TokenRulesTest {

    private final AuthProperties auth =
            new AuthProperties("http://issuer", "http://keys", "marketplace-api", List.of());

    private static Jwt token(String issuer, String audience, Instant expires) {
        return Jwt.withTokenValue("t").header("alg", "RS256").subject("u1").issuer(issuer)
                .audience(List.of(audience)).issuedAt(expires.minusSeconds(600)).expiresAt(expires).build();
    }

    private boolean accepted(Jwt jwt) {
        return !SecurityConfig.validator(auth).validate(jwt).hasErrors();
    }

    @Test
    void acceptsOnlyOurIssuerAndAudienceWhileTheTokenIsValid() {
        Instant later = Instant.now().plusSeconds(300);
        assertThat(accepted(token("http://issuer", "marketplace-api", later))).isTrue();
        assertThat(accepted(token("http://other", "marketplace-api", later))).isFalse();
        assertThat(accepted(token("http://issuer", "account", later))).isFalse();
        assertThat(accepted(token("http://issuer", "marketplace-api", Instant.now().minusSeconds(300)))).isFalse();
    }

    @Test
    void readsRolesFromTheRealmClaim() {
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "RS256").subject("u1")
                .claim("preferred_username", "amira")
                .claim("realm_access", Map.of("roles", List.of("ADMIN"))).build();

        assertThat(CurrentUser.of(jwt)).isEqualTo(new CurrentUser("u1", "amira", true));
    }
}
