package br.com.mantensy.dto;

import java.time.LocalDateTime;

public record VinculoTelegramResponse(String url, LocalDateTime expiraEm) {
}
