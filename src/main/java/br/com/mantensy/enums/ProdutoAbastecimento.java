package br.com.mantensy.enums;

import java.util.Arrays;
import java.util.Optional;
import java.util.Set;

public enum ProdutoAbastecimento {

	GASOLINA_COMUM("Gasolina Comum", Set.of(TipoCombustivel.GASOLINA, TipoCombustivel.FLEX)),
	GASOLINA_ADITIVADA("Gasolina Aditivada", Set.of(TipoCombustivel.GASOLINA, TipoCombustivel.FLEX)),
	GASOLINA_PREMIUM("Gasolina Premium", Set.of(TipoCombustivel.GASOLINA, TipoCombustivel.FLEX)),
	ETANOL("Etanol", Set.of(TipoCombustivel.FLEX)),
	DIESEL_S500("Diesel S500 (Comum)", Set.of(TipoCombustivel.DIESEL)),
	DIESEL_S10("Diesel S10", Set.of(TipoCombustivel.DIESEL));

	private final String descricao;
	private final Set<TipoCombustivel> tiposCombustivelPermitidos;

	ProdutoAbastecimento(String descricao, Set<TipoCombustivel> tiposCombustivelPermitidos) {
		this.descricao = descricao;
		this.tiposCombustivelPermitidos = tiposCombustivelPermitidos;
	}

	public String getDescricao() {
		return descricao;
	}

	public boolean permitidoPara(TipoCombustivel tipoCombustivel) {
		return tiposCombustivelPermitidos.contains(tipoCombustivel);
	}

	public static Optional<ProdutoAbastecimento> localizarPorDescricao(String descricao) {
		if (descricao == null) {
			return Optional.empty();
		}

		String descricaoNormalizada = descricao.trim();
		return Arrays.stream(values())
				.filter(produto -> produto.descricao.equalsIgnoreCase(descricaoNormalizada))
				.findFirst();
	}
}
