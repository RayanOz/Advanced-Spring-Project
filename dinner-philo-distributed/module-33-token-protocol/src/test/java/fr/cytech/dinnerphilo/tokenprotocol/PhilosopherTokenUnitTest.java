package fr.cytech.dinnerphilo.tokenprotocol;

import fr.cytech.dinnerphilo.tokenprotocol.dto.OkDto;
import fr.cytech.dinnerphilo.tokenprotocol.dto.TokenRequestDto;
import fr.cytech.dinnerphilo.tokenprotocol.dto.TokenTransferDto;
import fr.cytech.dinnerphilo.tokenprotocol.service.PeerBroadcastService;
import fr.cytech.dinnerphilo.tokenprotocol.service.PhilosopherService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Queue;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PhilosopherTokenUnitTest {

    @Mock
    private PeerBroadcastService peerBroadcastService;

    @InjectMocks
    private PhilosopherService philosopherService;

    @BeforeEach
    void setUp() {
        // Configure le service en tant que node 1 (sans jeton initial)
        ReflectionTestUtils.setField(philosopherService, "port", 8092);
        ReflectionTestUtils.invokeMethod(philosopherService, "init");
    }

    @Test
    void testRicartAgrawalaPriorityLowerTimestampWins() {
        // Node 1 émet une demande à ts = 10
        philosopherService.askFork(1L, 10L);
        verify(peerBroadcastService).broadcastRequest(eq(0L), any(TokenRequestDto.class));

        // Node 0 émet une demande plus ancienne (ts = 5 < 10) -> Node 1 doit immédiatement répondre OK
        TokenRequestDto higherPriorityReq = new TokenRequestDto(0L, 1L, 5L);
        philosopherService.addRequest(higherPriorityReq);

        ArgumentCaptor<OkDto> okCaptor = ArgumentCaptor.forClass(OkDto.class);
        verify(peerBroadcastService).sendOk(eq(0L), okCaptor.capture());
        assertEquals(1L, okCaptor.getValue().getFromNodeId());
    }

    @Test
    void testRicartAgrawalaPriorityHigherTimestampDeferredInQueue() {
        // Node 1 émet une demande prioritaire à ts = 4
        philosopherService.askFork(1L, 4L);

        // Node 0 émet une demande plus tardive (ts = 9 > 4) -> Node 1 diffère l'OK et met en file
        TokenRequestDto lowerPriorityReq = new TokenRequestDto(0L, 1L, 9L);
        philosopherService.addRequest(lowerPriorityReq);

        verify(peerBroadcastService, never()).sendOk(anyLong(), any());
        @SuppressWarnings("unchecked")
        Queue<TokenRequestDto> queue = (Queue<TokenRequestDto>) ReflectionTestUtils.getField(philosopherService, "requestQueue");
        assertNotNull(queue);
        assertEquals(1, queue.size());
        assertEquals(0L, queue.peek().getRequesterId());
    }

    @Test
    void testRicartAgrawalaTieBreakingByNodeId() {
        // Égalité d'estampille ts = 7 : node 0 < node 1 donc node 0 gagne
        philosopherService.askFork(1L, 7L);
        philosopherService.addRequest(new TokenRequestDto(0L, 1L, 7L));

        verify(peerBroadcastService).sendOk(eq(0L), any(OkDto.class));
    }

    @Test
    void testTokenReceptionTriggersCriticalSectionAndForwardsTokenOnExit() throws Exception {
        // Node 1 demande la fourchette, reçoit OK de node 0, puis reçoit le jeton
        philosopherService.askFork(1L, 2L);
        philosopherService.onOkReceive(new OkDto(0L, 1L));

        // Une requête concurrente moins prioritaire arrive pendant l'attente
        philosopherService.addRequest(new TokenRequestDto(0L, 1L, 8L));

        TokenTransferDto token = new TokenTransferDto();
        token.setForkId(1L);
        token.setTs(2L);
        philosopherService.onTokenArrive(token);

        // Après la section critique (2000ms), le jeton doit être transféré à node 0
        verify(peerBroadcastService, timeout(4000)).sendToken(eq(0L), any(TokenTransferDto.class));
        AtomicBoolean hasToken = (AtomicBoolean) ReflectionTestUtils.getField(philosopherService, "hasToken");
        assertFalse(hasToken.get(), "Le jeton ne doit plus être détenu après transfert");
    }

    @Test
    void testErrorHandlingWhenPeerIsUnreachable() {
        doThrow(new RuntimeException("Connection refused"))
                .when(peerBroadcastService).broadcastRequest(anyLong(), any());

        assertThrows(RuntimeException.class, () -> philosopherService.askFork(1L, 1L));
    }

    @Test
    void testPeerBroadcastServiceUsesConfiguredDockerUrls() {
        fr.cytech.dinnerphilo.tokenprotocol.service.PeerBroadcastService service =
                new fr.cytech.dinnerphilo.tokenprotocol.service.PeerBroadcastService();
        org.springframework.web.client.RestTemplate rt = new org.springframework.web.client.RestTemplate();
        ReflectionTestUtils.setField(service, "restTemplate", rt);
        ReflectionTestUtils.setField(service, "node0Url", "http://token-node-0:8091/");
        ReflectionTestUtils.setField(service, "node1Url", "http://token-node-1:8092");

        org.springframework.test.web.client.MockRestServiceServer mockServer =
                org.springframework.test.web.client.MockRestServiceServer.createServer(rt);
        mockServer.expect(org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo("http://token-node-0:8091/philo/request"))
                .andExpect(org.springframework.test.web.client.match.MockRestRequestMatchers.method(org.springframework.http.HttpMethod.POST))
                .andRespond(org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess("ok", org.springframework.http.MediaType.TEXT_PLAIN));
        mockServer.expect(org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo("http://token-node-1:8092/philo/ok"))
                .andExpect(org.springframework.test.web.client.match.MockRestRequestMatchers.method(org.springframework.http.HttpMethod.POST))
                .andRespond(org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess("ok", org.springframework.http.MediaType.TEXT_PLAIN));

        service.broadcastRequest(0L, new TokenRequestDto(1L, 1L, 1L));
        service.sendOk(1L, new OkDto(0L, 1L));
        mockServer.verify();
    }
}
