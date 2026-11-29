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
    void testOnlyOneNeighborGetsSharedFork() throws InterruptedException {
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

        System.out.println("Voisin autorisé à manger (avec verrou) : " + eating);
        assertEquals(1, eating.size(),
                "Avec verrou, un seul des deux voisins obtient la fourchette 2.");
    }
}
