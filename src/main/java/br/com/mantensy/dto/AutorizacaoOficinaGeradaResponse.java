package br.com.mantensy.dto;

import java.time.LocalDateTime;

public record AutorizacaoOficinaGeradaResponse(String codigo, LocalDateTime dataExpiracao) {
}
