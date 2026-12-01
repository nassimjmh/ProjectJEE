package jee.philosophe.protocol;

import java.util.List;

public record Request(int philosopherId, long timestamp, List<Integer> forks) {}
