package com.claimsworkbench;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class HealthTest {
    record Health(String status) {}

    @Test
    void reportsHealthy(@LocalServerPort int port) {
        var health = RestClient.create().get()
                .uri("http://127.0.0.1:" + port + "/actuator/health")
                .retrieve().body(Health.class);
        assertThat(health).isEqualTo(new Health("UP"));
    }
}
