package fr.cytech.dinnerphilo.zklock.service;

import fr.cytech.dinnerphilo.zklock.model.PhilosopherState;
import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.recipes.locks.InterProcessMutex;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Service
public class ZkLockService {

    private final CuratorFramework curatorFramework;
    private final String lockBasePath;
    private final Map<Long, InterProcessMutex> lockMap = new ConcurrentHashMap<>();
    private PhilosopherState state = PhilosopherState.THINKING;

    @Value("${philosopher.id}")
    private Long philosopherId;

    public ZkLockService(CuratorFramework curatorFramework,
                         @Value("${zookeeper.lock-base-path}") String lockBasePath) {
        this.curatorFramework = curatorFramework;
        this.lockBasePath = lockBasePath;
    }

    public PhilosopherState getState() {
        return state;
    }

    public void setState(PhilosopherState state) {
        this.state = state;
    }

    public boolean tryAcquireLock(Long forkId) {
        String lockPath = lockBasePath + "/" + forkId;
        InterProcessMutex lock = lockMap.computeIfAbsent(forkId, id ->
                new InterProcessMutex(curatorFramework, lockPath)
        );
        try {
            boolean ok = lock.acquire(3, TimeUnit.SECONDS);
            if (ok) {
                state = PhilosopherState.HUNGRY;
            }
            return ok;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // ⚠️ Important : InterProcessMutex est lié au thread : seul le thread ayant acquis le verrou peut le libérer
    public boolean releaseLock(Long forkId) {
        InterProcessMutex lock = lockMap.get(forkId);
        if (lock == null) return false;
        try {
            lock.release();
            state = PhilosopherState.THINKING;
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}
