package br.com.mantensy.dto;

import br.com.mantensy.enums.TipoCombustivel;

public record VeiculoAutorizadoResponse(
		String marca,
		String modelo,
		String placa,
		Integer ano,
		TipoCombustivel tipoCombustivel) {
}
