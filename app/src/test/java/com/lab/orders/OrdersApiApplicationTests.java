package com.lab.orders;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.actuate.observability.AutoConfigureObservability;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureObservability
class OrdersApiApplicationTests {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void shouldReturnExistingOrder() {
        ResponseEntity<Map> response = restTemplate.getForEntity("/pedidos/1001", Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("id")).isEqualTo(1001);
        assertThat(response.getBody().get("cliente")).isEqualTo("Cliente Teste");
        assertThat(response.getBody().get("valor")).isEqualTo(199.9);
        assertThat(response.getBody().get("status")).isEqualTo("PAGO");
    }

    @Test
    void shouldReturnNotFoundForNonExistentOrder() {
        ResponseEntity<String> response = restTemplate.getForEntity("/pedidos/9999", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void shouldReturnInternalServerErrorOnSimulationEndpoint() {
        ResponseEntity<Map> response = restTemplate.getForEntity("/simulacao/erro", Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).containsEntry("simulacao", "erro");
    }

    @Test
    void shouldExposeActuatorHealthEndpoint() {
        ResponseEntity<String> response = restTemplate.getForEntity("/actuator/health", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("\"status\":\"UP\"");
    }

    @Test
    void shouldExposePrometheusMetricsWithHttpRequestHistograms() {
        restTemplate.getForEntity("/pedidos/1001", String.class);

        ResponseEntity<String> response = restTemplate.getForEntity("/actuator/prometheus", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("http_server_requests_seconds_bucket");
    }

    @Test
    void shouldReturnNotFoundWhenCheckingAvailabilityForUnknownOrder() {
        ResponseEntity<String> response = restTemplate.getForEntity("/pedidos/9999/disponibilidade", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }
}
