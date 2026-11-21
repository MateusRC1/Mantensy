package br.com.mantensy.service;

import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;

public interface ArmazenamentoFotoVeiculo {

	String armazenar(MultipartFile foto);

	ConteudoFotoVeiculo carregar(String nomeArquivo);

	void remover(String nomeArquivo);

	record ConteudoFotoVeiculo(byte[] dados, MediaType tipoConteudo) {
	}
}
