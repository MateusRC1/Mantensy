package br.com.mantensy.repository;

import br.com.mantensy.enums.TipoRegistro;

public interface RegistroIndicadorAgregado {

	TipoRegistro getTipo();

	Integer getAno();

	Integer getMes();

	Long getQuantidade();

	Double getValorTotal();
}
