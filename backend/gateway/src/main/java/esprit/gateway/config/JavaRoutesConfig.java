package esprit.gateway.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * "Method 1" of the workshop: routes written in Java with a RouteLocator.
 * Only active with the profiles java-static (Part 2) or java-dynamic (Part 3), so that it never
 * mixes with the routes of application-static/dynamic.properties ("Method 2").
 *
 * Route = id + predicate (path) + uri.
 */
@Configuration
public class JavaRoutesConfig {

    /** Part 2, method 1: static, fixed address of each microservice, Eureka is not used. */
    @Bean
    @Profile("java-static")
    public RouteLocator staticRoutes(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("Candidat", r -> r.path("/api/candidates/**", "/api/addresses/**")
                        .uri("http://localhost:8081"))
                .route("Job", r -> r.path("/api/jobs/**", "/api/categories/**")
                        .uri("http://localhost:8082"))
                .build();
    }

    /** Part 3, method 1: dynamic, lb://name = find the instances in Eureka and load balance between them. */
    @Bean
    @Profile("java-dynamic")
    public RouteLocator dynamicRoutes(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("Candidat", r -> r.path("/api/candidates/**", "/api/addresses/**")
                        .uri("lb://candidat"))
                .route("Job", r -> r.path("/api/jobs/**", "/api/categories/**")
                        .uri("lb://job"))
                .build();
    }
}
