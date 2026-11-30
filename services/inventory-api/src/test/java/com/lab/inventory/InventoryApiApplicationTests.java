package com.lab.inventory;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"lab.inventory.delay-ms=50"}
)
class InventoryApiApplicationTests {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void shouldReturnAvailableInventoryForNormalScenario() {
        ResponseEntity<Map> res = restTemplate.getForEntity("/estoque/1001?cenario=normal", Map.class);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getBody()).containsEntry("disponivel", true);
        assertThat(res.getBody()).containsEntry("cenario", "normal");
    }

    @Test
    void shouldReturnAvailableInventoryForSlowScenario() {
        ResponseEntity<Map> res = restTemplate.getForEntity("/estoque/1001?cenario=lento", Map.class);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getBody()).containsEntry("cenario", "lento");
    }

    @Test
    void shouldReturnInternalServerErrorForErrorScenario() {
        ResponseEntity<Map> res = restTemplate.getForEntity("/estoque/1001?cenario=erro", Map.class);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(res.getBody()).containsEntry("cenario", "erro");
    }

    @Test
    void shouldReturnNotFoundForUnknownOrder() {
        ResponseEntity<String> res = restTemplate.getForEntity("/estoque/9999", String.class);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void shouldExposeHealthEndpoint() {
        ResponseEntity<String> res = restTemplate.getForEntity("/actuator/health", String.class);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getBody()).contains("\"status\":\"UP\"");
    }
}
