package jee.monitor;

import org.springframework.web.bind.annotation.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@RestController
@RequestMapping("/api/monitor")
public class MonitorController {

    private static final int RECENT_EVENTS = 20;

    private final List<Event> history = new ArrayList<>();
    private final Map<Integer, Event> lastEvent = new TreeMap<>();
    private final Map<Integer, Integer> meals = new TreeMap<>();
    private final Map<Integer, Integer> forkUsers = new HashMap<>();
    private final List<String> violations = new ArrayList<>();

    @PostMapping("/event")
    public synchronized void receiveEvent(@RequestBody Event event) {
        history.add(event);
        lastEvent.put(event.philosopherId(), event);
        if ("EATING".equals(event.state())) {
            for (int fork : event.forks()) {
                Integer user = forkUsers.put(fork, event.philosopherId());
                if (user != null && user != event.philosopherId()) {
                    String violation = "Fourchette " + fork + " utilisée par P" + user + " et P" + event.philosopherId();
                    violations.add(violation);
                    System.err.println("VIOLATION : " + violation);
                }
            }
        }
        if ("DONE".equals(event.state())) {
            meals.merge(event.philosopherId(), 1, Integer::sum);
            for (int fork : event.forks()) {
                forkUsers.remove(fork, event.philosopherId());
            }
        }
        System.out.println("Reçu - Philosophe: " + event.philosopherId()
                + " | État: " + event.state()
                + " | Fourchettes: " + event.forks()
                + " | Horloge: " + event.logicalClock());
    }

    @GetMapping("/history")
    public synchronized List<Event> getHistory() {
        return new ArrayList<>(history);
    }

    @GetMapping("/violations")
    public synchronized List<String> getViolations() {
        return new ArrayList<>(violations);
    }

    @GetMapping("/state")
    public synchronized Map<String, Object> getState() {
        List<Map<String, Object>> philosophers = new ArrayList<>();
        for (Event e : lastEvent.values()) {
            Map<String, Object> p = new LinkedHashMap<>();
            p.put("id", e.philosopherId());
            p.put("state", e.state());
            p.put("forks", e.forks());
            p.put("logicalClock", e.logicalClock());
            p.put("meals", meals.getOrDefault(e.philosopherId(), 0));
            philosophers.add(p);
        }
        List<Event> recent = new ArrayList<>(
                history.subList(Math.max(0, history.size() - RECENT_EVENTS), history.size()));
        Collections.reverse(recent);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("philosophers", philosophers);
        res.put("recent", recent);
        res.put("totalEvents", history.size());
        res.put("violations", new ArrayList<>(violations));
        return res;
    }
}
