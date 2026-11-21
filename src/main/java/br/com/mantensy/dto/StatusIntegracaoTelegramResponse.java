package br.com.mantensy.dto;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record StatusIntegracaoTelegramResponse(boolean conectado, LocalDateTime dataVinculo) {
}
