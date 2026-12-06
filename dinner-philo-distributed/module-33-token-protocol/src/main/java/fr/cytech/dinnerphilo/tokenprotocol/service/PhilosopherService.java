package fr.cytech.dinnerphilo.tokenprotocol.service;

import fr.cytech.dinnerphilo.tokenprotocol.dto.OkDto;
import fr.cytech.dinnerphilo.tokenprotocol.dto.TokenRequestDto;
import fr.cytech.dinnerphilo.tokenprotocol.dto.TokenTransferDto;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Queue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class PhilosopherService {

    private static final Logger log = LoggerFactory.getLogger(PhilosopherService.class);

    @Autowired
    private PeerBroadcastService peerBroadcastService;

    @Value("${server.port}")
    private int port;

    private long nodeId;
    private long peerId;

    private final AtomicBoolean waitingOk = new AtomicBoolean(false);
    private final AtomicBoolean inCritical = new AtomicBoolean(false);
    private final AtomicLong okCount = new AtomicLong(0);
    private long myFork;
    private long myTs;

    private final AtomicBoolean hasToken = new AtomicBoolean(false);
    private final Queue<TokenRequestDto> requestQueue = new LinkedBlockingQueue<>();

    @PostConstruct
    void init() {
        if (port == 8091) {
            nodeId = 0;
            peerId = 1;
            hasToken.set(true);
            log.info("===== Port {} -> node 0, détient le jeton initial =====", port);
        } else if (port == 8092) {
            nodeId = 1;
            peerId = 0;
            hasToken.set(false);
            log.info("===== Port {} -> node 1, sans jeton initial =====", port);
        } else {
            throw new RuntimeException("Port uniquement autorisé : 8091 (node0) / 8092 (node1)");
        }
    }

    public void askFork(long targetForkId, long logicalTs) {
        log.info("Node {} demande fork={}, ts={}", nodeId, targetForkId, logicalTs);
        myFork = targetForkId;
        myTs = logicalTs;
        waitingOk.set(true);
        okCount.set(0);

        TokenRequestDto req = new TokenRequestDto();
        req.setRequesterId(nodeId);
        req.setTargetForkId(targetForkId);
        req.setLogicalTs(logicalTs);

        peerBroadcastService.broadcastRequest(peerId, req);
    }

    public void addRequest(TokenRequestDto dto) {
        if (dto.getRequesterId() == nodeId) {
            return;
        }

        // Priorité Ricart-Agrawala : différer si déjà en section critique ou si notre demande est prioritaire
        boolean shouldReplyOk;
        if (inCritical.get()) {
            shouldReplyOk = false;
        } else if (!waitingOk.get()) {
            shouldReplyOk = true;
        } else {
            if (dto.getLogicalTs() < myTs) {
                shouldReplyOk = true;
            } else if (dto.getLogicalTs() == myTs) {
                shouldReplyOk = dto.getRequesterId() < nodeId;
            } else {
                shouldReplyOk = false;
            }
        }

        if (shouldReplyOk) {
            OkDto ok = new OkDto(nodeId, dto.getTargetForkId());
            peerBroadcastService.sendOk(dto.getRequesterId(), ok);
        } else {
            requestQueue.offer(dto);
        }
    }

    public void onOkReceive(OkDto dto) {
        if (dto.getFromNodeId() == nodeId) {
            return;
        }
        long cnt = okCount.incrementAndGet();

        if (cnt >= 1 && waitingOk.get() && hasToken.get()) {
            enterCritical();
        }
    }

    public void onTokenArrive(TokenTransferDto dto) {
        hasToken.set(true);
        if (waitingOk.get() && okCount.get() >= 1) {
            enterCritical();
        }
    }

    private void enterCritical() {
        if (!waitingOk.compareAndSet(true, false)) {
            return;
        }
        inCritical.set(true);
        log.info("===== Node {} [ENTREE SECTION CRITIQUE] fork={} =====", nodeId, myFork);
        new Thread(() -> {
            try {
                Thread.sleep(2000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            releaseFork(myFork);
        }).start();
    }

    private void releaseFork(long forkId) {
        log.info("===== Node {} [SORTIE SECTION CRITIQUE] fork={} =====", nodeId, forkId);
        inCritical.set(false);
        hasToken.set(false);

        TokenRequestDto nextReq = requestQueue.poll();
        if (nextReq != null) {
            // Envoyer l'acquittement différé ainsi que le jeton au demandeur en attente
            peerBroadcastService.sendOk(nextReq.getRequesterId(), new OkDto(nodeId, nextReq.getTargetForkId()));
            TokenTransferDto token = new TokenTransferDto();
            token.setForkId(nextReq.getTargetForkId());
            token.setTs(nextReq.getLogicalTs());
            peerBroadcastService.sendToken(nextReq.getRequesterId(), token);
        }
    }
}