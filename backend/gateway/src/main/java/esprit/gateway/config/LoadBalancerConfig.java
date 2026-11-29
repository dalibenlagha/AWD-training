package esprit.gateway.config;

import esprit.gateway.loadbalancer.CandidatLoadBalancerConfig;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cloud.loadbalancer.annotation.LoadBalancerClient;
import org.springframework.context.annotation.Configuration;

/**
 * Part 3, question 3: use the Random algorithm for the "candidat" service only.
 * The other services (job, meeting, notification) keep the default algorithm (Round Robin).
 *
 * Off by default, so that question 2.b observes the default algorithm.
 * To switch it on: atelier.loadbalancer.candidat=random (application.properties or
 * program argument --atelier.loadbalancer.candidat=random).
 */
@Configuration
@ConditionalOnProperty(name = "atelier.loadbalancer.candidat", havingValue = "random")
@LoadBalancerClient(name = "candidat", configuration = CandidatLoadBalancerConfig.class)
public class LoadBalancerConfig {
}
