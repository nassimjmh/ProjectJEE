package jee.philosophe;

import jee.philosophe.protocol.TokenService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class PhilosopherRunner implements CommandLineRunner {

    private final TokenService tokenService;
    private final boolean autostart;

    public PhilosopherRunner(TokenService tokenService,
                             @Value("${philosopher.autostart:true}") boolean autostart) {
        this.tokenService = tokenService;
        this.autostart = autostart;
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
        Thread.sleep((long) (Math.random() * 2000 + 1000));
    }

    private void eat() throws InterruptedException {
        Thread.sleep((long) (Math.random() * 2000 + 1000));
    }
}
