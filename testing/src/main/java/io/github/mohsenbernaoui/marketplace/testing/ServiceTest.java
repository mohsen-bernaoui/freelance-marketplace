package io.github.mohsenbernaoui.marketplace.testing;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.mysql.MySQLContainer;

/** The real service against a real MySQL; only the token and the other services are stood in for. */
@SpringBootTest(properties = "eureka.client.enabled=false")
@AutoConfigureMockMvc
public abstract class ServiceTest {

    @ServiceConnection
    static final MySQLContainer MYSQL = new MySQLContainer("mysql:8.4");

    static {
        MYSQL.start();
    }

    @Autowired
    protected MockMvc mvc;

    protected static JwtRequestPostProcessor as(String userId) {
        return jwt().jwt(token -> token.subject(userId).claim("name", "Test " + userId));
    }

    protected static JwtRequestPostProcessor admin() {
        return jwt()
                .jwt(token -> token.subject("admin").claim("name", "Test admin")
                        .claim("realm_access", Map.of("roles", List.of("ADMIN"))))
                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    protected static JwtRequestPostProcessor service() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_service"));
    }
}
