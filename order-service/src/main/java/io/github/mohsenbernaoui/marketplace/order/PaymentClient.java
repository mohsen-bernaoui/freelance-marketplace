package io.github.mohsenbernaoui.marketplace.order;

import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.client.OAuth2ClientHttpRequestInterceptor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Asks the payment service to give money back, signed in as this service rather than as a user. */
@Component
class PaymentClient {

    private final RestClient payments;

    PaymentClient(@Value("${marketplace.payment-url}") String url, ClientRegistrationRepository registrations,
            OAuth2AuthorizedClientService authorized) {
        OAuth2ClientHttpRequestInterceptor signIn = new OAuth2ClientHttpRequestInterceptor(
                new AuthorizedClientServiceOAuth2AuthorizedClientManager(registrations, authorized));
        Authentication self = new AnonymousAuthenticationToken("order-service", "order-service",
                AuthorityUtils.createAuthorityList("ROLE_service"));
        signIn.setClientRegistrationIdResolver(request -> "marketplace");
        signIn.setPrincipalResolver(request -> self);
        this.payments = RestClient.builder().baseUrl(url).requestInterceptor(signIn).build();
    }

    /** Safe to repeat: the payment service refunds an order only once. */
    void refund(Long orderId) {
        payments.post().uri("/internal/refunds").body(Map.of("orderId", orderId))
                .retrieve().toBodilessEntity();
    }
}
