package com.lab.orders.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * LAB-ONLY: Endpoints exclusivos do laboratorio para reproducao controlada
 * de lentidao e falhas operacionais durante exercicios de observabilidade.
 */
@RestController
@RequestMapping("/simulacao")
public class SimulationController {

    private static final Logger log = LoggerFactory.getLogger(SimulationController.class);

    private final long delayMs;

    public SimulationController(@Value("${lab.simulation.delay-ms:2000}") long delayMs) {
        this.delayMs = delayMs;
    }

    @GetMapping("/lentidao")
    public ResponseEntity<Map<String, Object>> simulateLatency() {
        log.warn("[LAB-ONLY] Simulacao de lentidao iniciada: delayMs={}", delayMs);
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            log.error("[LAB-ONLY] Simulacao de lentidao interrompida", ex);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("erro", "Simulacao de lentidao interrompida"));
        }
        log.info("[LAB-ONLY] Simulacao de lentidao concluida apos {} ms", delayMs);
        return ResponseEntity.ok(Map.of(
                "status", "ok",
                "simulacao", "lentidao",
                "latenciaMs", delayMs
        ));
    }

    @GetMapping("/erro")
    public ResponseEntity<Map<String, Object>> simulateError() {
        log.error("[LAB-ONLY] Simulacao de erro HTTP 500 acionada intencionalmente");
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of(
                        "erro", "Erro interno simulado para laboratorio de observabilidade",
                        "simulacao", "erro"
                ));
    }
}
