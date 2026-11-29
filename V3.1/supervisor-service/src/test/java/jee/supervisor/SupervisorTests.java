package jee.supervisor;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SupervisorTests {

    private static Thread philosopher(SupervisorController supervisor, CountDownLatch start,
                                      int id, int leftFork, int rightFork, List<Integer> eating) {
        return new Thread(() -> {
            try {
                start.await();
                if (supervisor.takeBothForks(leftFork, rightFork, id)) {
                    eating.add(id);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
    }

    @Test
    void testNeighborsBothGetSharedFork() throws InterruptedException {
        SupervisorController supervisor = new SupervisorController(5);
        CountDownLatch start = new CountDownLatch(1);
        List<Integer> eating = Collections.synchronizedList(new ArrayList<>());

        Thread p1 = philosopher(supervisor, start, 1, 1, 2, eating);
        Thread p2 = philosopher(supervisor, start, 2, 2, 3, eating);
        p1.start();
        p2.start();
        start.countDown();
        p1.join();
        p2.join();

        System.out.println("Voisins autorisés à manger en même temps : " + eating);
        assertEquals(2, eating.size(),
                "Faille attendue : sans verrou, P1 et P2 obtiennent tous les deux la fourchette 2.");
    }
}
