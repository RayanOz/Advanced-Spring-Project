package fr.cytech.dinnerphilo.tokenprotocol;

import fr.cytech.dinnerphilo.tokenprotocol.dto.TokenRequestDto;
import fr.cytech.dinnerphilo.tokenprotocol.service.PhilosopherService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

public class TokenProtocolIntegrationAndConcurrencyTest {

    @Test
    void testTwoDistributedNodesCoordinateTokenAndPreventSimultaneousOwnership() throws Exception {
        ConfigurableApplicationContext ctx0 = new SpringApplicationBuilder(Module33TokenProtocolApplication.class)
                .run("--server.port=8091");
        ConfigurableApplicationContext ctx1 = new SpringApplicationBuilder(Module33TokenProtocolApplication.class)
                .run("--server.port=8092");

        try {
            PhilosopherService node0 = ctx0.getBean(PhilosopherService.class);
            PhilosopherService node1 = ctx1.getBean(PhilosopherService.class);

            AtomicBoolean token0 = (AtomicBoolean) ReflectionTestUtils.getField(node0, "hasToken");
            AtomicBoolean token1 = (AtomicBoolean) ReflectionTestUtils.getField(node1, "hasToken");
            assertTrue(token0.get());
            assertFalse(token1.get());

            RestTemplate client = new RestTemplate();
            ExecutorService executor = Executors.newFixedThreadPool(2);
            CountDownLatch startGate = new CountDownLatch(1);

            // Les deux nœuds demandent la fourchette 1 simultanément (node 0 a ts=1, node 1 a ts=5)
            Future<String> req0 = executor.submit(() -> {
                startGate.await();
                return client.postForObject("http://127.0.0.1:8091/philo/ask",
                        new TokenRequestDto(0L, 1L, 1L), String.class);
            });
            Future<String> req1 = executor.submit(() -> {
                startGate.await();
                return client.postForObject("http://127.0.0.1:8092/philo/ask",
                        new TokenRequestDto(1L, 1L, 5L), String.class);
            });

            startGate.countDown();
            assertEquals("ask sent", req0.get(5, TimeUnit.SECONDS));
            assertEquals("ask sent", req1.get(5, TimeUnit.SECONDS));

            // Vérification continue pendant 5 secondes : jamais les deux nœuds ne détiennent le jeton ensemble
            for (int i = 0; i < 25; i++) {
                assertFalse(token0.get() && token1.get(),
                        "Violation d'exclusion mutuelle : les deux nœuds détiennent le jeton en même temps !");
                Thread.sleep(200);
            }

            // À l'issue des deux sections critiques (2 x 2s), le jeton a été transféré au nœud 1 puis libéré
            assertFalse(token0.get());
            assertFalse(token1.get());
            executor.shutdown();
        } finally {
            ctx1.close();
            ctx0.close();
        }
    }
}
