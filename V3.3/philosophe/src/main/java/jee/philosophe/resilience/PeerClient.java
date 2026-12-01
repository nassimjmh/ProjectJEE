package jee.philosophe.resilience;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryRegistry;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class PeerClient {

    private final RestTemplate restTemplate;
    // resiliencej4
    private final RetryRegistry retryRegistry;
    private final CircuitBreakerRegistry circuitBreakerRegistry;

    public PeerClient(RestTemplate restTemplate, RetryRegistry retryRegistry, CircuitBreakerRegistry circuitBreakerRegistry) {
        this.restTemplate = restTemplate;
        this.retryRegistry = retryRegistry;
        this.circuitBreakerRegistry = circuitBreakerRegistry;
        circuitBreakerRegistry.getEventPublisher().onEntryAdded(added ->
                added.getAddedEntry().getEventPublisher().onStateTransition(event ->
                        System.out.println("Disjoncteur vers " + event.getCircuitBreakerName() + " : " + event.getStateTransition())));
    }

    public boolean send(int peer, String url, Object message) {
        Retry retry = retryRegistry.retry("philosophe" + peer, "peers");
        CircuitBreaker circuitBreaker = circuitBreakerRegistry.circuitBreaker("philosophe" + peer, "peers");
        Runnable call = () -> restTemplate.postForObject(url, message, Void.class);
        try {
            Retry.decorateRunnable(retry, CircuitBreaker.decorateRunnable(circuitBreaker, call)).run();
            return true;
        } catch (Exception e) {
            System.err.println("P" + peer + " indisponible, message abandonné (" + url + ") : " + e.getMessage());
            return false;
        }
    }
}
