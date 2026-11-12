package br.com.mantensy.service;

import java.time.Year;

import br.com.mantensy.exception.AnoVeiculoInvalidoException;

public final class ValidadorAnoVeiculo {

	public static final int ANO_MINIMO = 1886;

	private ValidadorAnoVeiculo() {
	}

	public static int anoMaximo() {
		return Year.now().getValue() + 1;
	}

	public static boolean ehValido(Integer ano) {
		return ano == null || ano >= ANO_MINIMO && ano <= anoMaximo();
	}

	public static void validar(Integer ano) {
		if (!ehValido(ano)) {
			throw new AnoVeiculoInvalidoException(ANO_MINIMO, anoMaximo());
		}
	}
}
