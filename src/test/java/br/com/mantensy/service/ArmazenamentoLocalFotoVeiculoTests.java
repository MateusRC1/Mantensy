package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.util.unit.DataSize;

import br.com.mantensy.config.FotoVeiculoProperties;
import br.com.mantensy.exception.FalhaArmazenamentoFotoVeiculoException;
import br.com.mantensy.exception.FotoVeiculoExcedeLimiteException;
import br.com.mantensy.exception.FotoVeiculoInvalidaException;

class ArmazenamentoLocalFotoVeiculoTests {

	@TempDir
	Path diretorio;

	private FotoVeiculoProperties propriedades;
	private ArmazenamentoLocalFotoVeiculo armazenamento;

	@BeforeEach
	void configurar() {
		propriedades = new FotoVeiculoProperties();
		propriedades.setDiretorio(diretorio.toString());
		propriedades.setTamanhoMaximo(DataSize.ofMegabytes(5));
		armazenamento = new ArmazenamentoLocalFotoVeiculo(propriedades);
	}

	@Test
	void deveArmazenarEConsultarJpegReprocessado() throws Exception {
		byte[] original = criarImagem("jpeg", 40, 30);
		String nome = armazenamento.armazenar(new MockMultipartFile(
				"foto", "nome-enviado-pelo-usuario.exe", "application/octet-stream", original));

		assertTrue(nome.matches("[0-9a-f-]{36}\\.jpg"));
		assertFalse(nome.contains("nome-enviado"));
		assertTrue(Files.isRegularFile(diretorio.resolve(nome)));
		var conteudo = armazenamento.carregar(nome);
		assertEquals(MediaType.IMAGE_JPEG, conteudo.tipoConteudo());
		assertEquals(40, ImageIO.read(new java.io.ByteArrayInputStream(conteudo.dados())).getWidth());
	}

	@Test
	void deveArmazenarEConsultarPngConformeConteudoReal() throws Exception {
		byte[] original = criarImagem("png", 25, 20);
		String nome = armazenamento.armazenar(new MockMultipartFile(
				"foto", "enganoso.jpg", MediaType.IMAGE_JPEG_VALUE, original));

		assertTrue(nome.endsWith(".png"));
		assertEquals(MediaType.IMAGE_PNG, armazenamento.carregar(nome).tipoConteudo());
	}

	@Test
	void deveGerarNomesUnicosEIgnorarNomeOriginal() throws Exception {
		byte[] imagem = criarImagem("png", 10, 10);
		String primeiro = armazenamento.armazenar(new MockMultipartFile("foto", "igual.png", "image/png", imagem));
		String segundo = armazenamento.armazenar(new MockMultipartFile("foto", "igual.png", "image/png", imagem));

		assertNotEquals(primeiro, segundo);
	}

	@Test
	void deveRejeitarArquivoVazio() {
		MockMultipartFile vazio = new MockMultipartFile("foto", "foto.png", "image/png", new byte[0]);
		assertThrows(FotoVeiculoInvalidaException.class, () -> armazenamento.armazenar(vazio));
	}

	@Test
	void deveRejeitarArquivoCorrompidoOuNaoImagem() {
		MockMultipartFile corrompido = new MockMultipartFile(
				"foto", "foto.jpg", "image/jpeg", new byte[] {1, 2, 3, 4, 5});
		assertThrows(FotoVeiculoInvalidaException.class, () -> armazenamento.armazenar(corrompido));
	}

	@Test
	void deveRejeitarArquivoAcimaDoLimite() {
		byte[] bytes = new byte[(int) DataSize.ofMegabytes(5).toBytes() + 1];
		MockMultipartFile grande = new MockMultipartFile("foto", "foto.png", "image/png", bytes);
		assertThrows(FotoVeiculoExcedeLimiteException.class, () -> armazenamento.armazenar(grande));
	}

	@Test
	void deveRejeitarDimensoesExcessivas() throws Exception {
		propriedades.setLarguraMaxima(10);
		MockMultipartFile larga = new MockMultipartFile(
				"foto", "foto.png", "image/png", criarImagem("png", 11, 5));
		assertThrows(FotoVeiculoExcedeLimiteException.class, () -> armazenamento.armazenar(larga));
	}

	@Test
	void deveRejeitarQuantidadeTotalDePixelsExcessiva() throws Exception {
		propriedades.setPixelsMaximos(20);
		MockMultipartFile imagem = new MockMultipartFile(
				"foto", "foto.png", "image/png", criarImagem("png", 5, 5));
		assertThrows(FotoVeiculoExcedeLimiteException.class, () -> armazenamento.armazenar(imagem));
	}

	@Test
	void deveRejeitarGifESvgMesmoComContentTypePermitido() throws Exception {
		byte[] gif = criarImagem("gif", 10, 10);
		MockMultipartFile arquivoGif = new MockMultipartFile("foto", "foto.jpg", "image/jpeg", gif);
		MockMultipartFile arquivoSvg = new MockMultipartFile(
				"foto", "foto.png", "image/png",
				"<svg xmlns=\"http://www.w3.org/2000/svg\"></svg>".getBytes(StandardCharsets.UTF_8));

		assertThrows(FotoVeiculoInvalidaException.class, () -> armazenamento.armazenar(arquivoGif));
		assertThrows(FotoVeiculoInvalidaException.class, () -> armazenamento.armazenar(arquivoSvg));
	}

	@Test
	void deveRemoverArquivoERejeitarCaminhoArbitrario() throws Exception {
		String nome = armazenamento.armazenar(new MockMultipartFile(
				"foto", "foto.png", "image/png", criarImagem("png", 10, 10)));

		armazenamento.remover(nome);

		assertFalse(Files.exists(diretorio.resolve(nome)));
		assertThrows(FalhaArmazenamentoFotoVeiculoException.class,
				() -> armazenamento.carregar("../segredo.png"));
	}

	private byte[] criarImagem(String formato, int largura, int altura) throws Exception {
		int tipo = "jpeg".equals(formato) ? BufferedImage.TYPE_INT_RGB : BufferedImage.TYPE_INT_ARGB;
		BufferedImage imagem = new BufferedImage(largura, altura, tipo);
		for (int x = 0; x < largura; x++) {
			for (int y = 0; y < altura; y++) {
				imagem.setRGB(x, y, Color.BLUE.getRGB());
			}
		}
		ByteArrayOutputStream saida = new ByteArrayOutputStream();
		assertTrue(ImageIO.write(imagem, formato, saida));
		return saida.toByteArray();
	}
}
