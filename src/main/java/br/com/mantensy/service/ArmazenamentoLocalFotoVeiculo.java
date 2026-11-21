package br.com.mantensy.service;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Iterator;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import br.com.mantensy.config.FotoVeiculoProperties;
import br.com.mantensy.exception.FalhaArmazenamentoFotoVeiculoException;
import br.com.mantensy.exception.FotoVeiculoExcedeLimiteException;
import br.com.mantensy.exception.FotoVeiculoInvalidaException;
import br.com.mantensy.exception.FotoVeiculoNaoEncontradaException;

@Service
public class ArmazenamentoLocalFotoVeiculo implements ArmazenamentoFotoVeiculo {

	private static final Pattern NOME_ARQUIVO_VALIDO = Pattern.compile(
			"[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.(jpg|png)");
	private static final Set<String> FORMATOS_JPEG = Set.of("jpeg", "jpg");

	private final FotoVeiculoProperties propriedades;
	private final Path diretorio;

	public ArmazenamentoLocalFotoVeiculo(FotoVeiculoProperties propriedades) {
		this.propriedades = propriedades;
		try {
			Path diretorioConfigurado = Path.of(propriedades.getDiretorio()).toAbsolutePath().normalize();
			Files.createDirectories(diretorioConfigurado);
			this.diretorio = diretorioConfigurado.toRealPath();
		}
		catch (IOException | RuntimeException exception) {
			throw new FalhaArmazenamentoFotoVeiculoException(exception);
		}
	}

	@Override
	public String armazenar(MultipartFile foto) {
		byte[] dadosOriginais = validarTamanhoELer(foto);
		ImagemValidada imagem = validarConteudo(dadosOriginais);
		String nomeArquivo = UUID.randomUUID() + "." + imagem.extensao();
		Path destino = resolverSeguro(nomeArquivo);
		Path temporario = null;

		try {
			temporario = Files.createTempFile(diretorio, ".foto-veiculo-", ".tmp");
			boolean gravada = ImageIO.write(imagem.imagem(), imagem.formatoEscrita(), temporario.toFile());
			if (!gravada || Files.size(temporario) == 0) {
				throw new FotoVeiculoInvalidaException("Não foi possível interpretar a imagem enviada.");
			}
			moverParaDestino(temporario, destino);
			return nomeArquivo;
		}
		catch (FotoVeiculoInvalidaException exception) {
			removerTemporario(temporario);
			throw exception;
		}
		catch (IOException exception) {
			removerTemporario(temporario);
			throw new FalhaArmazenamentoFotoVeiculoException(exception);
		}
	}

	@Override
	public ConteudoFotoVeiculo carregar(String nomeArquivo) {
		Path arquivo = resolverSeguro(nomeArquivo);
		if (!Files.isRegularFile(arquivo, LinkOption.NOFOLLOW_LINKS)) {
			throw new FotoVeiculoNaoEncontradaException();
		}

		try {
			byte[] dados = Files.readAllBytes(arquivo);
			MediaType tipo = nomeArquivo.endsWith(".png") ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG;
			return new ConteudoFotoVeiculo(dados, tipo);
		}
		catch (IOException exception) {
			throw new FalhaArmazenamentoFotoVeiculoException(exception);
		}
	}

	@Override
	public void remover(String nomeArquivo) {
		Path arquivo = resolverSeguro(nomeArquivo);
		try {
			Files.deleteIfExists(arquivo);
		}
		catch (IOException exception) {
			throw new FalhaArmazenamentoFotoVeiculoException(exception);
		}
	}

	private byte[] validarTamanhoELer(MultipartFile foto) {
		if (foto == null || foto.isEmpty()) {
			throw new FotoVeiculoInvalidaException("A foto não pode estar vazia.");
		}

		long tamanhoMaximo = propriedades.getTamanhoMaximo().toBytes();
		if (foto.getSize() > tamanhoMaximo) {
			throw new FotoVeiculoExcedeLimiteException("A foto excede o limite máximo permitido.");
		}

		try {
			byte[] dados = foto.getBytes();
			if (dados.length == 0) {
				throw new FotoVeiculoInvalidaException("A foto não pode estar vazia.");
			}
			if (dados.length > tamanhoMaximo) {
				throw new FotoVeiculoExcedeLimiteException("A foto excede o limite máximo permitido.");
			}
			return dados;
		}
		catch (IOException exception) {
			throw new FalhaArmazenamentoFotoVeiculoException(exception);
		}
	}

	private ImagemValidada validarConteudo(byte[] dados) {
		try (ImageInputStream entrada = ImageIO.createImageInputStream(new ByteArrayInputStream(dados))) {
			if (entrada == null) {
				throw imagemInvalida();
			}

			Iterator<ImageReader> leitores = ImageIO.getImageReaders(entrada);
			if (!leitores.hasNext()) {
				throw imagemInvalida();
			}

			ImageReader leitor = leitores.next();
			try {
				leitor.setInput(entrada, true, true);
				String formato = leitor.getFormatName().toLowerCase(Locale.ROOT);
				boolean jpeg = FORMATOS_JPEG.contains(formato);
				if (!jpeg && !"png".equals(formato)) {
					throw new FotoVeiculoInvalidaException("Apenas imagens JPEG e PNG são permitidas.");
				}

				int largura = leitor.getWidth(0);
				int altura = leitor.getHeight(0);
				validarDimensoes(largura, altura);
				BufferedImage imagemLida = leitor.read(0);
				if (imagemLida == null) {
					throw imagemInvalida();
				}

				BufferedImage imagemNormalizada = normalizarImagem(imagemLida, jpeg);
				return jpeg
						? new ImagemValidada(imagemNormalizada, "jpg", "jpeg")
						: new ImagemValidada(imagemNormalizada, "png", "png");
			}
			finally {
				leitor.dispose();
			}
		}
		catch (FotoVeiculoInvalidaException | FotoVeiculoExcedeLimiteException exception) {
			throw exception;
		}
		catch (IOException | RuntimeException exception) {
			throw imagemInvalida();
		}
	}

	private void validarDimensoes(int largura, int altura) {
		long pixels = (long) largura * altura;
		if (largura <= 0 || altura <= 0
				|| largura > propriedades.getLarguraMaxima()
				|| altura > propriedades.getAlturaMaxima()
				|| pixels > propriedades.getPixelsMaximos()) {
			throw new FotoVeiculoExcedeLimiteException("As dimensões da foto excedem o limite permitido.");
		}
	}

	private BufferedImage normalizarImagem(BufferedImage origem, boolean jpeg) {
		int tipo = jpeg ? BufferedImage.TYPE_INT_RGB : BufferedImage.TYPE_INT_ARGB;
		BufferedImage normalizada = new BufferedImage(origem.getWidth(), origem.getHeight(), tipo);
		Graphics2D graficos = normalizada.createGraphics();
		try {
			if (jpeg) {
				graficos.setColor(Color.WHITE);
				graficos.fillRect(0, 0, origem.getWidth(), origem.getHeight());
			}
			graficos.drawImage(origem, 0, 0, null);
		}
		finally {
			graficos.dispose();
		}
		return normalizada;
	}

	private Path resolverSeguro(String nomeArquivo) {
		if (nomeArquivo == null || !NOME_ARQUIVO_VALIDO.matcher(nomeArquivo).matches()) {
			throw new FalhaArmazenamentoFotoVeiculoException();
		}
		Path caminho = diretorio.resolve(nomeArquivo).normalize();
		if (!caminho.getParent().equals(diretorio)) {
			throw new FalhaArmazenamentoFotoVeiculoException();
		}
		return caminho;
	}

	private void moverParaDestino(Path temporario, Path destino) throws IOException {
		try {
			Files.move(temporario, destino, StandardCopyOption.ATOMIC_MOVE);
		}
		catch (AtomicMoveNotSupportedException exception) {
			Files.move(temporario, destino);
		}
	}

	private void removerTemporario(Path temporario) {
		if (temporario == null) {
			return;
		}
		try {
			Files.deleteIfExists(temporario);
		}
		catch (IOException ignored) {
			// O erro original do processamento é preservado.
		}
	}

	private FotoVeiculoInvalidaException imagemInvalida() {
		return new FotoVeiculoInvalidaException("A foto enviada está corrompida ou possui formato inválido.");
	}

	private record ImagemValidada(BufferedImage imagem, String extensao, String formatoEscrita) {
	}
}
