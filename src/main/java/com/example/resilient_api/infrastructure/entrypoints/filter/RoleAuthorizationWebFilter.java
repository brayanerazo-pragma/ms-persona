package com.example.resilient_api.infrastructure.entrypoints.filter;

import com.example.resilient_api.infrastructure.entrypoints.handler.ErrorResponseTranslator;
import com.example.resilient_api.infrastructure.entrypoints.handler.ErrorResponseWriter;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.List;

@Component
public class RoleAuthorizationWebFilter implements WebFilter {
    private final List<RouteRoleRule> rules;
    private final ErrorResponseTranslator translator;
    private final ErrorResponseWriter writer;

    public RoleAuthorizationWebFilter(List<RouteRoleRule> rules, ErrorResponseTranslator translator,
                                      ErrorResponseWriter writer) {
        this.rules = List.copyOf(rules);
        this.translator = translator;
        this.writer = writer;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        List<String> roles = exchange.getRequest().getHeaders().get("X-Role");
        for (RouteRoleRule rule : rules) {
            if (rule.matches(exchange.getRequest())
                    && (roles == null || roles.size() != 1 || !rule.allowedRoles().contains(roles.get(0)))) {
                return writer.write(exchange, translator.forbidden(rule.denialMessage()));
            }
        }
        return chain.filter(exchange);
    }
}
