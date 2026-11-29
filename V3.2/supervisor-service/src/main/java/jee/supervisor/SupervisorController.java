package jee.supervisor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/supervisor")
public class SupervisorController {

    public static final int FREE = -1;
    private final Map<Integer, Integer> forks = new HashMap<>();
    private final int forkCount;

    public SupervisorController(@Value("${supervisor.fork-count:5}") int forkCount) {
        this.forkCount = forkCount;
        for (int i = 1; i <= forkCount; i++) {
            forks.put(i, FREE);
        }
    }

    @PostMapping("/forks/take")
    public synchronized boolean takeBothForks(
            @RequestParam int leftFork,
            @RequestParam int rightFork,
            @RequestParam int philosopherId) {

        if (forks.getOrDefault(leftFork, -2) == FREE && forks.getOrDefault(rightFork, -2) == FREE) {

            try { Thread.sleep(15); } catch (InterruptedException ignored) {}

            forks.put(leftFork, philosopherId);
            forks.put(rightFork, philosopherId);

            System.out.println("Philosophe " + philosopherId + " a pris les fourchettes " + leftFork + " et " + rightFork);
            return true;
        }

        return false;
    }

    @PostMapping("/forks/release")
    public synchronized void releaseBothForks(
            @RequestParam int leftFork,
            @RequestParam int rightFork,
            @RequestParam int philosopherId) {

        if (forks.getOrDefault(leftFork, -2) == philosopherId) {
            forks.put(leftFork, FREE);
        }
        if (forks.getOrDefault(rightFork, -2) == philosopherId) {
            forks.put(rightFork, FREE);
        }
        System.out.println("Philosophe " + philosopherId + " a libéré les fourchettes " + leftFork + " et " + rightFork);
    }

    @PostMapping("/reset")
    public synchronized void reset() {
        for (int i = 1; i <= forkCount; i++) {
            forks.put(i, FREE);
        }
    }


    @GetMapping("/state")
    public synchronized Map<Integer, Integer> getState() {
        return new HashMap<>(forks);
    }
}
