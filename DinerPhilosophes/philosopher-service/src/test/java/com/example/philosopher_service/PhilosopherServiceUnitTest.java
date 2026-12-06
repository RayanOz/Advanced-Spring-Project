package com.example.philosopher_service;

import com.example.philosopher_service.model.Event;
import com.example.philosopher_service.model.PhilosopherState;
import com.example.philosopher_service.service.ForkClient;
import com.example.philosopher_service.service.MonitorClient;
import com.example.philosopher_service.service.PhilosopherService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PhilosopherServiceUnitTest {

    @Mock
    private MonitorClient monitorClient;

    @Mock
    private ForkClient forkClient;

    private PhilosopherService philosopherService;

    @BeforeEach
    void setUp() {
        philosopherService = new PhilosopherService(monitorClient, forkClient, 1);
    }

    @AfterEach
    void tearDown() {
        philosopherService.shutdown();
    }

    @Test
    void testStartIdempotencyAndInitialState() {
        assertEquals(PhilosopherState.THINKING, philosopherService.getPhilosopher().getState());
        assertEquals(0L, philosopherService.getPhilosopher().getLogicalClock());

        assertTrue(philosopherService.start(), "Le premier appel à start() doit démarrer la simulation");
        assertFalse(philosopherService.start(), "Un second appel simultané à start() doit être refusé");
    }

    @Test
    void testForkAcquisitionRetryAndGuaranteedRelease() {
        // Échoue 2 fois puis réussit à la 3e tentative
        when(forkClient.acquirePair(1, 2))
                .thenReturn(false)
                .thenReturn(false)
                .thenReturn(true);

        philosopherService.start();

        // Attendre que la paire de fourchettes soit acquise et relâchée après un cycle complet
        verify(forkClient, timeout(10000).atLeast(3)).acquirePair(1, 2);
        verify(forkClient, timeout(10000).atLeastOnce()).releasePair(1, 2);

        ArgumentCaptor<Event> eventCaptor = ArgumentCaptor.forClass(Event.class);
        verify(monitorClient, atLeast(4)).sendEvent(eventCaptor.capture());

        List<Event> events = eventCaptor.getAllValues();
        // Vérifie la croissance monotone de l'horloge logique
        for (int i = 1; i < events.size(); i++) {
            assertTrue(events.get(i).getLogicalClock() > events.get(i - 1).getLogicalClock(),
                    "L'horloge logique doit être strictement croissante");
        }
    }

    @Test
    void testResilienceWhenMonitorThrowsExceptionDuringEating() {
        // Laisse passer THINKING (1er appel) et HUNGRY (2e appel), puis échoue sur EATING (3e appel)
        doNothing()
                .doNothing()
                .doThrow(new RuntimeException("Monitor unreachable"))
                .when(monitorClient).sendEvent(any());
        when(forkClient.acquirePair(1, 2)).thenReturn(true);

        philosopherService.start();

        // Même si sendEvent échoue pendant EATING, le bloc finally doit impérativement libérer les fourchettes
        verify(forkClient, timeout(7000)).acquirePair(1, 2);
        verify(forkClient, timeout(7000)).releasePair(1, 2);
    }

    @Test
    void testAutoStartStartsOnlyWhenConfigured() {
        org.springframework.test.util.ReflectionTestUtils.setField(philosopherService, "autoStart", false);
        philosopherService.autoStartIfConfigured();
        assertFalse(philosopherService.isRunning());

        org.springframework.test.util.ReflectionTestUtils.setField(philosopherService, "autoStart", true);
        philosopherService.autoStartIfConfigured();
        assertTrue(philosopherService.isRunning());
    }
}