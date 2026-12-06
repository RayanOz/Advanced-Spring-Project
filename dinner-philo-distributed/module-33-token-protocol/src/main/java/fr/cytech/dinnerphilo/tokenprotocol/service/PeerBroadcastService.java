package fr.cytech.dinnerphilo.tokenprotocol.service;

import fr.cytech.dinnerphilo.tokenprotocol.dto.OkDto;
import fr.cytech.dinnerphilo.tokenprotocol.dto.TokenRequestDto;
import fr.cytech.dinnerphilo.tokenprotocol.dto.TokenTransferDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class PeerBroadcastService {

    @Autowired
    private RestTemplate restTemplate;

    @Value("${peer.node0.url:http://127.0.0.1:8091}")
    private String node0Url = "http://127.0.0.1:8091";

    @Value("${peer.node1.url:http://127.0.0.1:8092}")
    private String node1Url = "http://127.0.0.1:8092";

    private String getPeerUrl(long nodeId) {
        String url;
        if (nodeId == 0) {
            url = node0Url;
        } else if (nodeId == 1) {
            url = node1Url;
        } else {
            throw new RuntimeException("unknown node id");
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    public void broadcastRequest(long targetNodeId, TokenRequestDto req){
        String url = getPeerUrl(targetNodeId) + "/philo/request";
        restTemplate.postForObject(url, req, String.class);
    }

    public void sendOk(long targetNodeId, OkDto okDto){
        String url = getPeerUrl(targetNodeId) + "/philo/ok";
        restTemplate.postForObject(url, okDto, String.class);
    }

    public void sendToken(long targetNodeId, TokenTransferDto tokenDto){
        String url = getPeerUrl(targetNodeId) + "/philo/receive-token";
        restTemplate.postForObject(url, tokenDto, String.class);
    }
}
