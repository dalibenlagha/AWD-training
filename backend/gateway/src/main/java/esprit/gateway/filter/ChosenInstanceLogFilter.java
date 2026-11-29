package esprit.gateway.filter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.filter.ReactiveLoadBalancerClientFilter;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.URI;

import static org.springframework.cloud.gateway.support.ServerWebExchangeUtils.GATEWAY_REQUEST_URL_ATTR;
import static org.springframework.cloud.gateway.support.ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR;

/**
 * Prints one clear line per request: which route matched and which instance was chosen.
 * Runs just after the load balancer filter, so the lb://candidat address is already replaced
 * by the real address (host:port) of the chosen instance.
 * Used to answer questions 2.b and 3 (compare the ports, request after request).
 */
@Component
public class ChosenInstanceLogFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(ChosenInstanceLogFilter.class);

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        Route route = exchange.getAttribute(GATEWAY_ROUTE_ATTR);
        URI target = exchange.getAttribute(GATEWAY_REQUEST_URL_ATTR);
        if (route != null && target != null) {
            log.info("{} {} -> route {} -> instance {}:{}",
                    exchange.getRequest().getMethod(), exchange.getRequest().getURI().getPath(),
                    route.getId(), target.getHost(), target.getPort());
        }
        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        return ReactiveLoadBalancerClientFilter.LOAD_BALANCER_CLIENT_FILTER_ORDER + 1;
    }
}
