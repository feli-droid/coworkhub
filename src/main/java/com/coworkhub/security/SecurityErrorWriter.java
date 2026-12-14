package com.coworkhub.security;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Component
public class SecurityErrorWriter {

    private final Clock clock;

    public SecurityErrorWriter(Clock clock) {
        this.clock = clock;
    }

    public void write(HttpServletResponse response, HttpStatus status, String message, String code)
            throws IOException {
        String timestamp = Instant.now(clock).truncatedTo(ChronoUnit.SECONDS).toString();
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write("{\"error\":\"" + escape(message) + "\",\"codigo\":\"" + code
                + "\",\"timestamp\":\"" + timestamp + "\"}");
    }

    private String escape(String text) {
        return text.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}