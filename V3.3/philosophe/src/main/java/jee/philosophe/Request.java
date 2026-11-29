package jee.philosophe;

import java.util.List;

public record Request(int philosopherId, long timestamp, List<Integer> forks) {}
