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
    private final AtomicLong okCount = new AtomicLong(0);
    private long myFork;
    private long myTs;

    private final AtomicBoolean hasToken = new AtomicBoolean(false);
    private final Queue<TokenRequestDto> requestQueue = new LinkedBlockingQueue<>();

    @PostConstruct
    void init(){
        // 通过端口自动绑定nodeId，不再依赖JVM参数！
        if(port == 8091){
            nodeId = 0;
            peerId = 1;
            hasToken.set(true);
            log.info("===== 端口{} → 识别为节点0，初始持有令牌 =====", port);
        }else if(port == 8092){
            nodeId = 1;
            peerId = 0;
            hasToken.set(false);
            log.info("===== 端口{} → 识别为节点1，无初始令牌 =====", port);
        }else{
            throw new RuntimeException("端口只允许8091(node0) / 8092(node1)");
        }
    }

    public void askFork(long targetForkId, long logicalTs){
        log.info("节点{} 发起请求 fork={}, ts={}", nodeId, targetForkId, logicalTs);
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
        log.info("[DEBUG] 本节点={}, 收到请求：请求方={}, ts={}", nodeId, dto.getRequesterId(), dto.getLogicalTs());
        if (dto.getRequesterId() == nodeId) {
            log.info("节点{} 忽略自身发出的请求，跳过处理", nodeId);
            return;
        }

        // Ricart-Agrawala 优先级规则：(timestamp, nodeId)
        boolean shouldReplyOk;
        if(!waitingOk.get()){
            shouldReplyOk = true;
        }else{
            if(dto.getLogicalTs() < myTs){
                shouldReplyOk = true;
            }else if(dto.getLogicalTs() == myTs){
                shouldReplyOk = dto.getRequesterId() < nodeId;
            }else{
                shouldReplyOk = false;
            }
        }

        if(shouldReplyOk){
            log.info("节点{} → 回复OK给节点{}", nodeId, dto.getRequesterId());
            OkDto ok = new OkDto(nodeId, dto.getTargetForkId());
            peerBroadcastService.sendOk(dto.getRequesterId(), ok);
        }else{
            log.info("节点{} → 节点{}优先级更高，请求入队暂不回复OK", nodeId, dto.getRequesterId());
            requestQueue.offer(dto);
        }
    }

    public void onOkReceive(OkDto dto) {
        if (dto.getFromNodeId() == nodeId) {
            return;
        }
        log.info("节点{} 收到来自节点{} 的OK，fork={}", nodeId, dto.getFromNodeId(), dto.getForkId());
        long cnt = okCount.incrementAndGet();

        // 双节点场景：收到1个OK即集齐全部确认
        if(cnt >= 1 && waitingOk.get()){
            log.info("节点{} OK集齐，检查令牌状态", nodeId);
            if(hasToken.get()){
                enterCritical();
            }else{
                log.info("节点{} OK集齐，但没有令牌，等待令牌传递", nodeId);
            }
        }
    }

    public void onTokenArrive(TokenTransferDto dto) {
        log.info("节点{} 收到令牌 fork={}", nodeId, dto.getForkId());
        hasToken.set(true);
        if(waitingOk.get() && okCount.get() >= 1){
            enterCritical();
        }
    }

    private void enterCritical(){
        waitingOk.set(false);
        log.info("===== 节点{} 【进入临界区】 fork={} =====", nodeId, myFork);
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
        log.info("===== 节点{} 【退出临界区】 fork={} =====", nodeId, forkId);
        hasToken.set(false);

        TokenRequestDto nextReq = requestQueue.poll();
        if (nextReq != null) {
            log.info("节点{} → 转发令牌给节点{}", nodeId, nextReq.getRequesterId());
            TokenTransferDto token = new TokenTransferDto();
            token.setForkId(nextReq.getTargetForkId());
            token.setTs(nextReq.getLogicalTs());
            peerBroadcastService.sendToken(nextReq.getRequesterId(), token);
        } else {
            log.info("节点{} 队列无等待请求，令牌暂留释放", nodeId);
        }
    }
}
