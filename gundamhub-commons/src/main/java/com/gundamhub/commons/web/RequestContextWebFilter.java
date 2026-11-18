package com.gundamhub.commons.web;

import com.gundamhub.commons.logging.LogContext;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.core.Ordered;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

/**
 * Puts the correlation id and account id into the Reactor Context for every request, and echoes the
 * correlation id in the response. Header values that don't look like ids are dropped, so a caller can't
 * inject arbitrary text into the logs.
 */
public class RequestContextWebFilter implements WebFilter, Ordered {

    private static final Pattern SAFE_ID = Pattern.compile("^[A-Za-z0-9._-]{1,64}$");

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String correlationId = safeId(exchange.getRequest().getHeaders().getFirst(GatewayHeaders.CORRELATION_ID));
        if (correlationId == null) {
            correlationId = UUID.randomUUID().toString();
        }
        String accountId = safeId(exchange.getRequest().getHeaders().getFirst(GatewayHeaders.ACCOUNT_ID));
        exchange.getResponse().getHeaders().set(GatewayHeaders.CORRELATION_ID, correlationId);
        return chain.filter(exchange)
                .contextWrite(LogContext.with(LogContext.CORRELATION_ID, correlationId))
                .contextWrite(LogContext.with(LogContext.ACCOUNT_ID, accountId));
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 10;
    }

    private static String safeId(String value) {
        return value != null && SAFE_ID.matcher(value).matches() ? value : null;
    }
}
