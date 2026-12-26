package io.github.mohsenbernaoui.marketplace.common;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

/** Calls another service by the name it registered in Eureka. */
@Component
public class Services {

    private final LoadBalancerClient loadBalancer;
    private final JdkClientHttpRequestFactory requests;

    Services(LoadBalancerClient loadBalancer) {
        this.loadBalancer = loadBalancer;
        this.requests = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build());
        this.requests.setReadTimeout(Duration.ofSeconds(5));
    }

    /** A client for that service that passes on the caller's own token, so their rights apply there too. */
    public RestClient.Builder builder(String service) {
        ServiceInstance instance = loadBalancer.choose(service);
        if (instance == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Part of the marketplace is starting. Try again in a moment.");
        }
        return RestClient.builder().requestFactory(requests).baseUrl(instance.getUri().toString());
    }

    public RestClient asCaller(String service) {
        RestClient.Builder builder = builder(service);
        if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken caller) {
            builder.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + caller.getToken().getTokenValue());
        }
        return builder.build();
    }
}
