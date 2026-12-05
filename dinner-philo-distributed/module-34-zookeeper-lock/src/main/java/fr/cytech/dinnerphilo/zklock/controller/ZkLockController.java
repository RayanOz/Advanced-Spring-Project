package fr.cytech.dinnerphilo.zklock.controller;

import fr.cytech.dinnerphilo.zklock.model.PhilosopherState;
import fr.cytech.dinnerphilo.zklock.service.ZkLockService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/zkphilo")
public class ZkLockController {

    private final ZkLockService zkLockService;

    public ZkLockController(ZkLockService zkLockService) {
        this.zkLockService = zkLockService;
    }

    @GetMapping("/state")
    public PhilosopherState getState() {
        return zkLockService.getState();
    }

    @PostMapping("/eat/{forkId}")
    public String eat(@PathVariable Long forkId) throws InterruptedException {
        boolean ok = zkLockService.tryAcquireLock(forkId);
        if (!ok) {
            return "FAIL: impossible d'obtenir la fourchette " + forkId;
        }
        zkLockService.setState(PhilosopherState.EATING);
        Thread.sleep(2000);
        zkLockService.releaseLock(forkId);
        return "OK : a mangé, verrou libéré pour fourchette " + forkId;
    }
}
