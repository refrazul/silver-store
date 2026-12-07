package com.silverstore.common.web;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public final class Pages {
    public static final int MAX_SIZE = 100;

    private Pages() {}

    public static Pageable of(int page, int size, Sort sort) {
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_SIZE), sort);
    }

    /** Patrón LIKE en minúsculas, escapando comodines. Devuelve "%" si el texto está vacío. */
    public static String likePattern(String q) {
        if (q == null || q.isBlank()) return "%";
        String escaped = q.trim().toLowerCase()
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + escaped + "%";
    }
}
