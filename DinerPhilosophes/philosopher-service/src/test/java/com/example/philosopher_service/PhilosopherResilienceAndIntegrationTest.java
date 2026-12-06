package com.example.philosopher_service;

import com.example.philosopher_service.model.Event;
import com.example.philosopher_service.model.PhilosopherState;
import com.example.philosopher_service.service.ForkClient;
import com.example.philosopher_service.service.MonitorClient;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

public class PhilosopherResilienceAndIntegrationTest {

    @Test
    void testForkClientHandlesSupervisorOutageAndHttp503Gracefully() {
        ForkClient forkClient = new ForkClient();
        RestTemplate rt = (RestTemplate) ReflectionTestUtils.getField(forkClient, "restTemplate");
        MockRestServiceServer mockServer = MockRestServiceServer.createServer(rt);

        mockServer.expect(requestTo("http://localhost:8091/forks/1/2/acquire"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        boolean acquired = forkClient.acquirePair(1, 2);
        assertFalse(acquired, "Une indisponibilité HTTP 503 doit retourner false sans lever d'exception non gérée");
        mockServer.verify();
    }

    @Test
    void testMonitorClientHandlesDelayedAndFailingMonitorWithoutCrashing() {
        MonitorClient monitorClient = new MonitorClient();
        RestTemplate rt = (RestTemplate) ReflectionTestUtils.getField(monitorClient, "restTemplate");
        MockRestServiceServer mockServer = MockRestServiceServer.createServer(rt);

        mockServer.expect(requestTo("http://localhost:8090/events"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(request -> {
                    try {
                        Thread.sleep(300); // Simule une latence réseau
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                    return withServerError().createResponse(request);
                });

        assertDoesNotThrow(() ->
                monitorClient.sendEvent(new Event(1, PhilosopherState.EATING, 3L))
        );
        mockServer.verify();
    }

    @Test
    void testForkClientUsesConfiguredSupervisorUrl() {
        ForkClient forkClient = new ForkClient("http://supervisor-service:8091/forks/");
        RestTemplate rt = (RestTemplate) ReflectionTestUtils.getField(forkClient, "restTemplate");
        MockRestServiceServer mockServer = MockRestServiceServer.createServer(rt);

        mockServer.expect(requestTo("http://supervisor-service:8091/forks/1/2/acquire"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("acquired", org.springframework.http.MediaType.TEXT_PLAIN));

        assertTrue(forkClient.acquirePair(1, 2));
        mockServer.verify();
    }
}
