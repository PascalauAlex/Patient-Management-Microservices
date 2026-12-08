package com.pm.apigateway.filter;


import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import org.springframework.web.reactive.function.client.WebClient;


@Component
public class JwtValidationGatewayFilterFactory extends AbstractGatewayFilterFactory<Object> {
    private final WebClient webClient;


    public JwtValidationGatewayFilterFactory(WebClient.Builder webClientBuilder,
                                             @Value("${auth.service.url}") String authServiceUrl){ // Take as env var the authServiceUrl since it could change depending on environment
        /*
            Docker Auth Service Url: auth-service:4005
            AWS Auth Service Url: ecs.32dsah832jsad1l etc.
        */
        this.webClient = webClientBuilder.baseUrl(authServiceUrl).build(); // Create a webClient with a base url assigned to authService
    }

    @Override
    public GatewayFilter apply(Object config){
        return (exchange, chain) -> {
            // exchange => current request intercepted

           String token = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);

           // cancel the request if the auth token is not valid or according to the specification
           if (token == null || !token.startsWith("Bearer")){
               // Check if the token exist before commiting to validate the token on auth-service endpoint
               exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
               return exchange.getResponse().setComplete(); // return the actual response back to client
           }

           return webClient.get()
                   .uri("/validate")
                   .header(HttpHeaders.AUTHORIZATION,token)
                   .retrieve()
                   .toBodilessEntity() // No response body into response just status code
                   .then(chain.filter(exchange)); // continue the request (telling Spring that our process finished the request)
        };

    }
}
