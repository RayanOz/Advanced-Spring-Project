
package com.example.supervisor_service.service;

import java.util.HashMap;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.example.supervisor_service.model.Fork;

@Service
public class SupervisorService {

    private final Map<Integer, Fork> forks = new HashMap<>();

    public SupervisorService() {
        for (int i = 1; i <= 3; i++) {
            forks.put(i, new Fork(i));
        }
    }

    // Get all forks
    public synchronized Map<Integer, Fork> getAllForks() {
        return new HashMap<>(forks);
    }

    // Check whether one fork is available
    public synchronized boolean isAvailable(int forkId) {

        Fork fork = forks.get(forkId);

        return fork != null && fork.isAvailable();
    }

    // Acquire one fork
    public synchronized boolean acquireFork(int forkId) {

        Fork fork = forks.get(forkId);

        if (fork == null) {
            return false;
        }

        if (fork.isAvailable()) {

            fork.setAvailable(false);

            System.out.println("Fork " + forkId + " acquired");

            return true;
        }

        return false;
    }

    // Release one fork
    public synchronized void releaseFork(int forkId) {

        Fork fork = forks.get(forkId);

        if (fork != null) {

            fork.setAvailable(true);

            System.out.println("Fork " + forkId + " released");
        }
    }

    // Acquire two forks atomically
    public synchronized boolean acquirePair(
            int firstForkId,
            int secondForkId) {

        Fork firstFork = forks.get(firstForkId);
        Fork secondFork = forks.get(secondForkId);

        // Check whether both forks exist
        if (firstFork == null || secondFork == null) {
            return false;
        }

        // A philosopher cannot acquire the same fork twice
        if (firstForkId == secondForkId) {
            return false;
        }

        // Check whether both forks are available
        if (firstFork.isAvailable() && secondFork.isAvailable()) {

            // Acquire both forks
            firstFork.setAvailable(false);
            secondFork.setAvailable(false);

            System.out.println(
                "Forks " + firstForkId + " and "
                + secondForkId + " acquired together"
            );

            return true;
        }

        System.out.println(
            "Cannot acquire forks "
            + firstForkId + " and " + secondForkId
        );

        return false;
    }

    // Release two forks together
    public synchronized void releasePair(
            int firstForkId,
            int secondForkId) {

        Fork firstFork = forks.get(firstForkId);
        Fork secondFork = forks.get(secondForkId);

        if (firstFork != null && secondFork != null
                && firstForkId != secondForkId) {

            firstFork.setAvailable(true);
            secondFork.setAvailable(true);

            System.out.println(
                "Forks " + firstForkId + " and "
                + secondForkId + " released together"
            );
        }
    }
}
