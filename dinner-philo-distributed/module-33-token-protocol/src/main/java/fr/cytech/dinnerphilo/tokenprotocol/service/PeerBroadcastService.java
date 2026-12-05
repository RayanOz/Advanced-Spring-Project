package fr.cytech.dinnerphilo.tokenprotocol.service;

import fr.cytech.dinnerphilo.tokenprotocol.dto.OkDto;
import fr.cytech.dinnerphilo.tokenprotocol.dto.TokenRequestDto;
import fr.cytech.dinnerphilo.tokenprotocol.dto.TokenTransferDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class PeerBroadcastService {

    @Autowired
    private RestTemplate restTemplate;

    private String getPeerUrl(long nodeId){
        if(nodeId == 0){
            return "http://127.0.0.1:8091";
        }else if(nodeId == 1){
            return "http://127.0.0.1:8092";
        }
        throw new RuntimeException("unknown node id");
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
