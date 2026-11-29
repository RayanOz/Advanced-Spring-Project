
package com.example.supervisor_service;

import com.example.supervisor_service.service.SupervisorService;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

public class SupervisorServiceConcurrencyTest {

    @Test
    public void testConcurrentAcquire() throws Exception {

        // Create a new SupervisorService
        SupervisorService service = new SupervisorService();

        int threadCount = 30;

        ExecutorService executor =
                Executors.newFixedThreadPool(threadCount);

        // Wait until all threads are ready
        CountDownLatch ready =
                new CountDownLatch(threadCount);

        // Release all threads at the same time
        CountDownLatch start =
                new CountDownLatch(1);

        List<Future<Boolean>> results = new ArrayList<>();

        // Submit 30 concurrent tasks
        for (int i = 0; i < threadCount; i++) {

            Future<Boolean> result = executor.submit(() -> {

                ready.countDown();

                start.await();

                return service.acquireFork(1);
            });

            results.add(result);
        }

        // Wait for all threads to be ready
        assertTrue(
                ready.await(10, TimeUnit.SECONDS),
                "Threads did not become ready in time"
        );

        // Start all threads
        start.countDown();

        int successCount = 0;

        for (Future<Boolean> result : results) {
            if (result.get()) {
                successCount++;
            }
        }

        executor.shutdown();

        System.out.println("--------------------------------");
        System.out.println("Total threads: " + threadCount);
        System.out.println("Successful acquisitions: " + successCount);
        System.out.println("--------------------------------");

        // Check whether the race condition was reproduced
        assertTrue(
                successCount > 1,
                "Race condition was not reproduced"
        );
    }
}
