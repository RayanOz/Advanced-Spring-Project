package com.example.supervisor_service;

import com.example.supervisor_service.service.SupervisorService;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

public class SupervisorServiceConcurrencyTest {

    @Test
    public void testConcurrentSingleForkAcquireGuaranteesMutualExclusion() throws Exception {
        SupervisorService service = new SupervisorService();
        int threadCount = 30;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch ready = new CountDownLatch(threadCount);
        CountDownLatch start = new CountDownLatch(1);

        List<Future<Boolean>> results = new ArrayList<>();
        for (int i = 0; i < threadCount; i++) {
            results.add(executor.submit(() -> {
                ready.countDown();
                start.await();
                return service.acquireFork(1);
            }));
        }

        assertTrue(ready.await(10, TimeUnit.SECONDS));
        start.countDown();

        int successCount = 0;
        for (Future<Boolean> result : results) {
            if (result.get()) {
                successCount++;
            }
        }
        executor.shutdown();

        // Grâce à synchronized, une seule acquisition réussit tant que la fourchette n'est pas relâchée
        assertEquals(1, successCount, "Une fourchette ne doit jamais être attribuée à plusieurs philosophes simultanément");
    }

    @Test
    public void testConcurrentPairAcquirePreventsDeadlockAndOverAllocation() throws Exception {
        SupervisorService service = new SupervisorService();
        int philosophers = 3;
        int rounds = 50;
        ExecutorService executor = Executors.newFixedThreadPool(philosophers);
        AtomicInteger activeEaters = new AtomicInteger(0);
        AtomicInteger maxConcurrentEaters = new AtomicInteger(0);
        AtomicInteger totalMeals = new AtomicInteger(0);

        List<Callable<Void>> tasks = new ArrayList<>();
        for (int p = 1; p <= philosophers; p++) {
            final int id = p;
            final int f1 = id;
            final int f2 = (id % 3) + 1;
            tasks.add(() -> {
                for (int r = 0; r < rounds; r++) {
                    while (!service.acquirePair(f1, f2)) {
                        Thread.sleep(2);
                    }
                    int current = activeEaters.incrementAndGet();
                    maxConcurrentEaters.updateAndGet(prev -> Math.max(prev, current));
                    // Avec 3 fourchettes et 2 fourchettes par philosophe, au plus 1 philosophe mange à la fois
                    assertTrue(current <= 1, "Violation d'exclusion mutuelle : " + current + " philosophes mangent ensemble");
                    Thread.sleep(2);
                    activeEaters.decrementAndGet();
                    service.releasePair(f1, f2);
                    totalMeals.incrementAndGet();
                }
                return null;
            });
        }

        List<Future<Void>> futures = executor.invokeAll(tasks, 15, TimeUnit.SECONDS);
        executor.shutdown();
        for (Future<Void> f : futures) {
            assertFalse(f.isCancelled(), "Interblocage détecté : toutes les tâches n'ont pas terminé");
            f.get();
        }
        assertEquals(philosophers * rounds, totalMeals.get());
        assertEquals(1, maxConcurrentEaters.get());
    }
}
