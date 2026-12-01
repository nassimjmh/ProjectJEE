package jee.philosophe;

import jee.philosophe.protocol.TokenService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class PhilosopherRunner implements CommandLineRunner {

    private final TokenService tokenService;
    private final boolean autostart;
    private final long minMs;
    private final long maxMs;

    public PhilosopherRunner(TokenService tokenService,
                             @Value("${philosopher.autostart:true}") boolean autostart,
                             @Value("${philosopher.min-ms:1000}") long minMs,
                             @Value("${philosopher.max-ms:3000}") long maxMs) {
        this.tokenService = tokenService;
        this.autostart = autostart;
        this.minMs = minMs;
        this.maxMs = maxMs;
    }

    @Override
    public void run(String... args) {
        if (!autostart) return;
        new Thread(() -> {
            try {
                while (true) {
                    think();
                    if (tokenService.acquire()) {
                        eat();
                        tokenService.release();
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }).start();
    }

    private void think() throws InterruptedException {
        Thread.sleep((long) (Math.random() * (maxMs - minMs) + minMs));
    }

    private void eat() throws InterruptedException {
        Thread.sleep((long) (Math.random() * (maxMs - minMs) + minMs));
    }
}
