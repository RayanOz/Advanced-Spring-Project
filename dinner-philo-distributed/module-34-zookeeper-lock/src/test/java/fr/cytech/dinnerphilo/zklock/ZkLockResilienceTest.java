package fr.cytech.dinnerphilo.zklock;

import fr.cytech.dinnerphilo.zklock.model.PhilosopherState;
import fr.cytech.dinnerphilo.zklock.service.ZkLockService;
import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.CuratorFrameworkFactory;
import org.apache.curator.retry.ExponentialBackoffRetry;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

public class ZkLockResilienceTest {

    @Test
    void testGracefulFailureWhenZooKeeperIsUnavailable() {
        // Client pointant vers un port ZooKeeper fermé pour simuler une panne d'infrastructure
        CuratorFramework failingClient = CuratorFrameworkFactory.builder()
                .connectString("127.0.0.1:21999")
                .retryPolicy(new ExponentialBackoffRetry(100, 1))
                .connectionTimeoutMs(500)
                .sessionTimeoutMs(500)
                .build();
        failingClient.start();

        try {
            ZkLockService zkLockService = new ZkLockService(failingClient, "/dinner/philo/forklock");
            ReflectionTestUtils.setField(zkLockService, "philosopherId", 0L);

            boolean acquired = zkLockService.tryAcquireLock(1L);
            assertFalse(acquired, "En cas d'indisponibilité de ZooKeeper, tryAcquireLock doit retourner false proprement");
            assertEquals(PhilosopherState.THINKING, zkLockService.getState());
            assertFalse(zkLockService.releaseLock(99L), "Relâcher un verrou inexistant doit retourner false");
        } finally {
            failingClient.close();
        }
    }
}
