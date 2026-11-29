package esprit.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * API Gateway: the single entry point of JobBoard (port 8085).
 * The routes are chosen with a Spring profile (see application-*.properties and config/JavaRoutesConfig):
 * dynamic (default), static, java-static, java-dynamic.
 */
@SpringBootApplication
@EnableDiscoveryClient
public class GatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }
}
