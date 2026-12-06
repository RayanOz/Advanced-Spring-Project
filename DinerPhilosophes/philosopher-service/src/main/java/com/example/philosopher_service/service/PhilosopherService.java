
package com.example.philosopher_service.service;

import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import com.example.philosopher_service.model.Event;
import com.example.philosopher_service.model.Philosopher;
import com.example.philosopher_service.model.PhilosopherState;

import jakarta.annotation.PreDestroy;

@Service
public class PhilosopherService {

    private final Philosopher philosopher;
    private final MonitorClient monitorClient;
    private final ForkClient forkClient;

    private final Random random = new Random();

    private final AtomicBoolean running =
            new AtomicBoolean(false);

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private final int firstForkId;
    private final int secondForkId;

    @Value("${philosopher.auto-start:false}")
    private boolean autoStart;

    public PhilosopherService(
            MonitorClient monitorClient,
            ForkClient forkClient,
            @Value("${philosopher.id:1}") int philosopherId) {

        this.monitorClient = monitorClient;
        this.forkClient = forkClient;

        this.philosopher = new Philosopher(philosopherId);

        this.firstForkId = philosopherId;
        this.secondForkId = (philosopherId % 3) + 1;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void autoStartIfConfigured() {
        if (autoStart) {
            start();
        }
    }

    public Philosopher getPhilosopher() {
        return philosopher;
    }

    public boolean isRunning() {
        return running.get();
    }

    public boolean start() {

        if (!running.compareAndSet(false, true)) {
            return false;
        }

        executor.submit(this::runSimulation);

        return true;
    }

    private void runSimulation() {

        try {

            while (running.get()) {

                // Thinking
                changeState(PhilosopherState.THINKING);

                Thread.sleep(random.nextInt(3000) + 2000);

                // Hungry
                changeState(PhilosopherState.HUNGRY);

                // Acquire both forks atomically
                boolean acquired = acquireBothForks();

                if (!acquired) {
                    break;
                }

                try {

                    // Eating
                    changeState(PhilosopherState.EATING);

                    Thread.sleep(random.nextInt(3000) + 2000);

                } finally {

                    // Release both forks together
                    forkClient.releasePair(
                            firstForkId,
                            secondForkId
                    );
                }

                // Done
                changeState(PhilosopherState.DONE);

                Thread.sleep(1000);
            }

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

        } finally {

            running.set(false);
        }
    }

    private boolean acquireBothForks()
            throws InterruptedException {

        while (running.get()) {

            boolean acquired = forkClient.acquirePair(
                    firstForkId,
                    secondForkId
            );

            if (acquired) {

                System.out.println(
                        "Philosopher " + philosopher.getId()
                        + " acquired both forks"
                );

                return true;
            }

            // Retry after a short delay
            Thread.sleep(500);
        }

        return false;
    }

    public void stop() {
        running.set(false);
    }

    private void changeState(PhilosopherState state) {

        philosopher.setState(state);

        philosopher.incrementLogicalClock();

        Event event = new Event(
                philosopher.getId(),
                state,
                philosopher.getLogicalClock()
        );

        System.out.println(
                "Philosopher " + philosopher.getId()
                + " -> " + state
                + " | Logical clock: "
                + philosopher.getLogicalClock()
        );

        monitorClient.sendEvent(event);
    }

    @PreDestroy
    public void shutdown() {

        running.set(false);

        executor.shutdownNow();
    }
}
