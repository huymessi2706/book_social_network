package com.devteria.gateway.configuration;

import com.devteria.gateway.dto.response.ApiResponse;
import com.devteria.gateway.dto.response.IntrospectResponse;
import com.devteria.gateway.service.IdentityService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

@RequiredArgsConstructor
@Component
@Slf4j
@FieldDefaults(level = AccessLevel.PACKAGE, makeFinal = true)
public class AuthenticationFilter implements GlobalFilter, Ordered {
    @Value("${app.prefix}")
    @NonFinal
    private  String prefix;

    IdentityService identityService;
    ObjectMapper objectMapper;

    @NonFinal
    private String [] publicEndpoint = {"/identity/auth/.*", "/identity/users/registration", "/notification/email/send",
                                        "/file/media/download/.*"};

    @Override
    public int getOrder() {
        return -1;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        List<String> headers = exchange.getRequest().getHeaders().get(HttpHeaders.AUTHORIZATION);

        if(isPublic(exchange.getRequest()))
            return chain.filter(exchange);

        if(CollectionUtils.isEmpty(headers)){
            return unauthenticated(exchange.getResponse());
        }

        String token = headers.getFirst().replace("Bearer ", "");
        log.info("token:{}",token);

        return identityService.introspect(token).flatMap(introspectResponse -> {
           if(introspectResponse.getResult().isValid())
               return chain.filter(exchange);
           return unauthenticated(exchange.getResponse());
        }).onErrorResume(throwable -> unauthenticated(exchange.getResponse()));
    }

    private boolean isPublic(ServerHttpRequest request){
        return Arrays.stream(publicEndpoint).anyMatch(s -> request.getURI().getPath().matches(prefix + s));
    }

    private Mono<Void> unauthenticated(ServerHttpResponse response){
        ApiResponse<IntrospectResponse> apiResponse = ApiResponse.
                <IntrospectResponse>builder()
                .code(1401)
                .message("unauthenticated")
                .build();

        String body = null;
        try {
            body = objectMapper.writeValueAsString(apiResponse);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }

        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().add(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);

        return response.writeWith(
            Mono.just(response.bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8)))
        );
    }

}
