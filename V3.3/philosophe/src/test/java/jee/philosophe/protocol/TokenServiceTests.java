package jee.philosophe.protocol;

import jee.philosophe.kafka.Event;
import jee.philosophe.kafka.EventPublisher;
import jee.philosophe.resilience.PeerClient;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.RetryRegistry;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TokenServiceTests {

    @Test
    void testTokenGoesToOldestRequest() throws InterruptedException {
        EventPublisher noMonitor = new EventPublisher(null, null) {
            @Override
            public void publish(Event event) {
            }
        };
        PeerClient noNetwork = new PeerClient(null, RetryRegistry.ofDefaults(), CircuitBreakerRegistry.ofDefaults()) {
            @Override
            public boolean send(int peer, String url, Object message) {
                return true;
            }
        };
        TokenService p1 = new TokenService(1, 18081, 18080, 5, "localhost", 60000, noNetwork, noMonitor);

        Thread hungryP1 = new Thread(() -> {
            try {
                p1.acquire();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        hungryP1.start();
        Thread.sleep(500);

        p1.receiveRequest(new Request(3, 10, List.of(3, 1)));
        assertTrue(p1.hasToken(1), "P1 a faim depuis plus longtemps que P3 : il garde F1.");

        p1.receiveRequest(new Request(2, 0, List.of(2, 1)));
        assertFalse(p1.hasToken(1), "La demande de P2 est plus ancienne que celle de P1 : F1 part chez P2.");

        hungryP1.interrupt();
    }
}
