package com.silverstore.order.service;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Component;

/** Identificadores legibles y difíciles de adivinar: PED-261207-K7M3Q. */
@Component
public class OrderNumberGenerator {

    private static final char[] ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ".toCharArray();
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyMMdd");
    private final SecureRandom random = new SecureRandom();

    public String next(ZoneId zone) {
        StringBuilder sb = new StringBuilder("PED-").append(LocalDate.now(zone).format(DATE)).append('-');
        for (int i = 0; i < 5; i++) sb.append(ALPHABET[random.nextInt(ALPHABET.length)]);
        return sb.toString();
    }
}
