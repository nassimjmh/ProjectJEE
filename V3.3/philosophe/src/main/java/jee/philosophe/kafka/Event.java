package jee.philosophe.kafka;

import java.util.List;

public record Event(int philosopherId, String state, long logicalClock, List<Integer> forks) {}
