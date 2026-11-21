package br.com.mantensy.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Validated
@ConfigurationProperties(prefix = "mantensy.fotos-veiculos")
public class FotoVeiculoProperties {

	@NotBlank
	private String diretorio = "./dados/fotos-veiculos";

	@NotNull
	private DataSize tamanhoMaximo = DataSize.ofMegabytes(5);

	@Positive
	private int larguraMaxima = 4096;

	@Positive
	private int alturaMaxima = 4096;

	@Positive
	private long pixelsMaximos = 16_777_216L;

	public String getDiretorio() {
		return diretorio;
	}

	public void setDiretorio(String diretorio) {
		this.diretorio = diretorio;
	}

	public DataSize getTamanhoMaximo() {
		return tamanhoMaximo;
	}

	public void setTamanhoMaximo(DataSize tamanhoMaximo) {
		this.tamanhoMaximo = tamanhoMaximo;
	}

	public int getLarguraMaxima() {
		return larguraMaxima;
	}

	public void setLarguraMaxima(int larguraMaxima) {
		this.larguraMaxima = larguraMaxima;
	}

	public int getAlturaMaxima() {
		return alturaMaxima;
	}

	public void setAlturaMaxima(int alturaMaxima) {
		this.alturaMaxima = alturaMaxima;
	}

	public long getPixelsMaximos() {
		return pixelsMaximos;
	}

	public void setPixelsMaximos(long pixelsMaximos) {
		this.pixelsMaximos = pixelsMaximos;
	}
}
