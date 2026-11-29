package esprit.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// Starts the gateway without Eureka, only to check that the configuration loads
@SpringBootTest(properties = "eureka.client.enabled=false")
class GatewayApplicationTests {

    @Test
    void contextLoads() {
    }
}
