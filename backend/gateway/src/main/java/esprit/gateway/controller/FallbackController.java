package esprit.gateway.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * Bonus (circuit breaker): answer sent by the gateway itself when Candidat is down
 * or when the circuit is OPEN, instead of an error.
 */
@RestController
public class FallbackController {

    @RequestMapping("/fallback/candidat")
    public Mono<ResponseEntity<Map<String, Object>>> candidatFallback() {
        return Mono.just(ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                "message", "Service Candidat temporairement indisponible",
                "degraded", true)));
    }
}
