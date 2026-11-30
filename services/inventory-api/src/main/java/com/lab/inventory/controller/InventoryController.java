package com.lab.inventory.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/estoque")
public class InventoryController {

    private static final Logger log = LoggerFactory.getLogger(InventoryController.class);

    private final long delayMs;

    public InventoryController(@Value("${lab.inventory.delay-ms:2000}") long delayMs) {
        this.delayMs = delayMs;
    }

    @GetMapping("/{pedidoId}")
    public ResponseEntity<Map<String, Object>> checkInventory(
            @PathVariable Long pedidoId,
            @RequestParam(name = "cenario", defaultValue = "normal") String cenario
    ) {
        if (!Long.valueOf(1001L).equals(pedidoId)) {
            log.warn("Item de estoque nao encontrado para pedidoId={}", pedidoId);
            return ResponseEntity.notFound().build();
        }

        switch (cenario) {
            case "normal":
                log.info("Consulta de estoque concluida: pedidoId={}, cenario=normal", pedidoId);
                return ResponseEntity.ok(Map.of(
                        "pedidoId", pedidoId,
                        "produto", "Kit Observabilidade Lab",
                        "disponivel", true,
                        "quantidade", 12,
                        "cenario", "normal"
                ));
            case "lento":
                log.warn("[LAB-ONLY] Simulacao de lentidao no estoque iniciada: pedidoId={}, delayMs={}",
                        pedidoId, delayMs);
                try {
                    Thread.sleep(delayMs);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    log.error("[LAB-ONLY] Simulacao de lentidao interrompida", ex);
                    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                            .body(Map.of("erro", "Simulacao interrompida", "cenario", "lento"));
                }
                log.info("[LAB-ONLY] Consulta de estoque concluida apos atraso simulado: pedidoId={}", pedidoId);
                return ResponseEntity.ok(Map.of(
                        "pedidoId", pedidoId,
                        "produto", "Kit Observabilidade Lab",
                        "disponivel", true,
                        "quantidade", 12,
                        "cenario", "lento"
                ));
            case "erro":
                log.error("[LAB-ONLY] Erro intencional simulado na inventory-api para pedidoId={}", pedidoId);
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body(Map.of(
                                "erro", "Falha interna simulada na inventory-api",
                                "pedidoId", pedidoId,
                                "cenario", "erro"
                        ));
            default:
                return ResponseEntity.badRequest()
                        .body(Map.of("erro", "Cenario invalido. Use normal, lento ou erro."));
        }
    }
}
