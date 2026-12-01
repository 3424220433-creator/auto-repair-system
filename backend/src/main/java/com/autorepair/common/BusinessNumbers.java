package com.autorepair.common;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

public final class BusinessNumbers {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private BusinessNumbers() {
    }

    public static String next(String prefix) {
        return prefix + LocalDateTime.now().format(TIME) + "-"
                + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}
