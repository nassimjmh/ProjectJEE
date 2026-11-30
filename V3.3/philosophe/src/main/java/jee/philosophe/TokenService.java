package jee.philosophe;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

@Service
public class TokenService {

    private final int philosopherId;
    private final int philosopherCount;
    private final int basePort;
    private final String peerHost;
    private final String monitorUrl;
    private final RestTemplate restTemplate;

    private long logicalClock = 0;
    private boolean eating = false;
    private final Set<Integer> tokens = new TreeSet<>();
    private final Map<Integer, Long> tokenVersions = new HashMap<>();
    private final Map<Integer, Request> requests = new HashMap<>();
    private final Map<Integer, Long> finishedRequests = new HashMap<>();

    public TokenService(
            @Value("${philosopher.id:0}") int configuredId,
            @Value("${server.port:8081}") int serverPort,
            @Value("${philosopher.base-port:8080}") int basePort,
            @Value("${philosopher.count:5}") int philosopherCount,
            @Value("${philosopher.peer-host:localhost}") String peerHost,
            @Value("${monitor.url}") String monitorUrl,
            RestTemplate restTemplate) {
        this.philosopherId = configuredId > 0 ? configuredId : serverPort - basePort;
        this.philosopherCount = philosopherCount;
        this.basePort = basePort;
        this.peerHost = peerHost;
        this.monitorUrl = monitorUrl;
        this.restTemplate = restTemplate;
        tokens.add(philosopherId);
        tokenVersions.put(philosopherId, 0L);
    }

    private List<Integer> chooseForks() {
        int otherFork = philosopherId;
        while (otherFork == philosopherId) {
            otherFork = (int) (Math.random() * philosopherCount) + 1;
        }
        return List.of(philosopherId, otherFork);
    }

    public void acquire() throws InterruptedException {
        Request request;
        synchronized (this) {
            logicalClock++;
            request = new Request(philosopherId, logicalClock, chooseForks());
            requests.put(philosopherId, request);
        }
        System.out.println("P" + philosopherId + " demande " + request.forks() + " (horloge " + request.timestamp() + ")");
        sendEvent("HUNGRY", request.forks());
        broadcast("/request", request);

        synchronized (this) {
            while (!tokens.containsAll(request.forks())) {
                wait();
            }
            eating = true;
        }
        System.out.println("P" + philosopherId + " a les jetons " + request.forks() + " et mange");
        sendEvent("EATING", request.forks());
    }

    public void release() {
        Request request;
        synchronized (this) {
            request = requests.get(philosopherId);
        }
        sendEvent("DONE", request.forks());

        synchronized (this) {
            eating = false;
            requests.remove(philosopherId);
            finishedRequests.put(philosopherId, request.timestamp());
            broadcast("/done", request);
            giveTokens();
        }
    }

    public synchronized void receiveRequest(Request request) {
        logicalClock = Math.max(logicalClock, request.timestamp()) + 1;
        if (request.timestamp() <= finishedRequests.getOrDefault(request.philosopherId(), -1L)) {
            return;
        }
        requests.put(request.philosopherId(), request);
        giveTokens();
    }

    public synchronized void receiveDone(Request request) {
        finishedRequests.merge(request.philosopherId(), request.timestamp(), Math::max);
        Request known = requests.get(request.philosopherId());
        if (known != null && known.timestamp() <= request.timestamp()) {
            requests.remove(request.philosopherId());
        }
        giveTokens();
    }

    public synchronized void receiveToken(Token token) {
        if (token.version() <= tokenVersions.getOrDefault(token.fork(), -1L)) {
            return;
        }
        tokens.add(token.fork());
        tokenVersions.put(token.fork(), token.version());
        System.out.println("P" + philosopherId + " reçoit le jeton F" + token.fork());
        giveTokens();
        notifyAll();
    }

    private void giveTokens() {
        Request myRequest = requests.get(philosopherId);
        for (int fork : new ArrayList<>(tokens)) {
            if (eating && myRequest.forks().contains(fork)) {
                continue;
            }
            Request oldest = oldestRequestFor(fork);
            if (oldest != null && oldest.philosopherId() != philosopherId) {
                tokens.remove(fork);
                long version = tokenVersions.get(fork) + 1;
                tokenVersions.put(fork, version);
                System.out.println("P" + philosopherId + " donne le jeton F" + fork + " à P" + oldest.philosopherId());
                sendInBackground(oldest.philosopherId(), "/token", new Token(fork, version));
            }
        }
    }

    private Request oldestRequestFor(int fork) {
        Request oldest = null;
        for (Request request : requests.values()) {
            if (request.forks().contains(fork) && (oldest == null || isOlder(request, oldest))) {
                oldest = request;
            }
        }
        return oldest;
    }

    private static boolean isOlder(Request a, Request b) {
        if (a.timestamp() != b.timestamp()) {
            return a.timestamp() < b.timestamp();
        }
        return a.philosopherId() < b.philosopherId();
    }

    private void broadcast(String path, Request request) {
        for (int peer = 1; peer <= philosopherCount; peer++) {
            if (peer != philosopherId) {
                sendInBackground(peer, path, request);
            }
        }
    }

    private void sendInBackground(int peer, String path, Object message) {
        String host = peerHost.replace("{id}", String.valueOf(peer));
        String url = "http://" + host + ":" + (basePort + peer) + "/api/philosopher" + path;
        Thread sender = new Thread(() -> {
            while (true) {
                try {
                    restTemplate.postForObject(url, message, Void.class);
                    return;
                } catch (Exception e) {
                    System.err.println("P" + peer + " injoignable (" + path + "), nouvel essai dans 500 ms");
                }
                try {
                    Thread.sleep(500);
                } catch (InterruptedException e) {
                    return;
                }
            }
        });
        sender.setDaemon(true);
        sender.start();
    }

    private void sendEvent(String state, List<Integer> forks) {
        long clock;
        synchronized (this) {
            clock = ++logicalClock;
        }
        try {
            restTemplate.postForObject(monitorUrl, new Event(philosopherId, state, clock, forks), Void.class);
        } catch (Exception e) {
            System.err.println("Impossible de joindre le moniteur : " + e.getMessage());
        }
    }

    public synchronized boolean hasToken(int fork) {
        return tokens.contains(fork);
    }

    public synchronized Map<String, Object> getState() {
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("id", philosopherId);
        state.put("logicalClock", logicalClock);
        state.put("eating", eating);
        state.put("tokens", new ArrayList<>(tokens));
        state.put("requests", new ArrayList<>(requests.values()));
        return state;
    }
}
