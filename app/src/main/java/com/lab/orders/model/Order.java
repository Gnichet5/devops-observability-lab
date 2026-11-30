package com.lab.orders.model;

import java.math.BigDecimal;

public record Order(
        Long id,
        String cliente,
        BigDecimal valor,
        String status
) {
}
