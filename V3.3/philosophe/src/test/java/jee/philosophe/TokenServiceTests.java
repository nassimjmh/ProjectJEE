package jee.philosophe;

import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestTemplate;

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
        TokenService p1 = new TokenService(1, 18081, 18080, 5, "localhost", new RestTemplate(), noMonitor);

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
