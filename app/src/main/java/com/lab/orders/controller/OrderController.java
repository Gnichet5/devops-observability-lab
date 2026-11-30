package com.lab.orders.controller;

import com.lab.orders.model.Order;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.net.http.HttpTimeoutException;
import java.net.SocketTimeoutException;
import java.time.Duration;
import java.util.Map;

@RestController
@RequestMapping("/pedidos")
public class OrderController {

    private static final Logger log = LoggerFactory.getLogger(OrderController.class);

    private static final Map<Long, Order> ORDERS = Map.of(
            1001L, new Order(1001L, "Cliente Teste", new BigDecimal("199.90"), "PAGO")
    );

    private final RestClient inventoryClient;

    public OrderController(@Value("${inventory.api.base-url:http://inventory-api:8081}") String inventoryBaseUrl) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(4));

        this.inventoryClient = RestClient.builder()
                .baseUrl(inventoryBaseUrl)
                .requestFactory(requestFactory)
                .build();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Order> getOrder(@PathVariable Long id) {
        Order order = ORDERS.get(id);
        if (order == null) {
            log.warn("Pedido nao encontrado: id={}", id);
            return ResponseEntity.notFound().build();
        }
        log.info("Pedido consultado com sucesso: id={}, status={}", id, order.status());
        return ResponseEntity.ok(order);
    }

    @GetMapping("/{id}/disponibilidade")
    public ResponseEntity<Map<String, Object>> getOrderAvailability(
            @PathVariable Long id,
            @RequestParam(name = "cenario", defaultValue = "normal") String cenario
    ) {
        Order order = ORDERS.get(id);
        if (order == null) {
            log.warn("Pedido nao encontrado ao consultar disponibilidade: id={}", id);
            return ResponseEntity.notFound().build();
        }

        log.info("Consultando disponibilidade do pedido id={} na inventory-api (cenario={})", id, cenario);
        try {
            Map<String, Object> inventory = inventoryClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/estoque/{id}")
                            .queryParam("cenario", cenario)
                            .build(id))
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});

            log.info("Disponibilidade obtida com sucesso para pedido id={} (cenario={})", id, cenario);
            return ResponseEntity.ok(Map.of(
                    "pedido", order,
                    "estoque", inventory != null ? inventory : Map.of(),
                    "cenario", cenario
            ));
        } catch (RestClientResponseException ex) {
            log.error("Erro HTTP da inventory-api ao consultar pedido id={}: status={}",
                    id, ex.getStatusCode().value(), ex);
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .body(Map.of(
                            "erro", "Falha ao consultar servico de estoque",
                            "pedidoId", id,
                            "dependencyStatus", ex.getStatusCode().value(),
                            "cenario", cenario
                    ));
        } catch (RestClientException ex) {
            if (isTimeoutException(ex)) {
                log.error("Timeout ao aguardar resposta da inventory-api para pedido id={}", id, ex);
                return ResponseEntity.status(HttpStatus.GATEWAY_TIMEOUT)
                        .body(Map.of(
                                "erro", "Timeout ao aguardar resposta do servico de estoque",
                                "pedidoId", id,
                                "cenario", cenario
                        ));
            }
            log.error("Falha de conexao ou indisponibilidade da inventory-api ao consultar pedido id={}", id, ex);
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of(
                            "erro", "Servico de estoque inacessivel ou indisponivel",
                            "pedidoId", id,
                            "cenario", cenario
                    ));
        }
    }

    private boolean isTimeoutException(Throwable ex) {
        Throwable current = ex;
        while (current != null) {
            if (current instanceof HttpTimeoutException || current instanceof SocketTimeoutException) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
