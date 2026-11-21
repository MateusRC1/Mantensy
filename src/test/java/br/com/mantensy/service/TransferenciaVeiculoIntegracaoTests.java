package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import br.com.mantensy.dto.TransferenciaVeiculoResponse;
import br.com.mantensy.entity.PropriedadeVeiculo;
import br.com.mantensy.entity.RegistroVeiculo;
import br.com.mantensy.entity.TransferenciaVeiculo;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.entity.Veiculo;
import br.com.mantensy.enums.OrigemRegistro;
import br.com.mantensy.enums.StatusRegistroVeiculo;
import br.com.mantensy.enums.StatusTransferencia;
import br.com.mantensy.enums.TipoRegistro;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.exception.AcessoNegadoException;
import br.com.mantensy.exception.TransferenciaNaoEstaPendenteException;
import br.com.mantensy.repository.PropriedadeVeiculoRepository;
import br.com.mantensy.repository.RegistroVeiculoRepository;
import br.com.mantensy.repository.TransferenciaVeiculoRepository;
import br.com.mantensy.repository.UsuarioRepository;
import br.com.mantensy.repository.VeiculoRepository;

@SpringBootTest
class TransferenciaVeiculoIntegracaoTests {

	@Autowired
	private TransferenciaVeiculoService transferenciaVeiculoService;

	@Autowired
	private AutorizacaoVeiculoService autorizacaoVeiculoService;

	@Autowired
	private FotoVeiculoService fotoVeiculoService;

	@Autowired
	private ArmazenamentoFotoVeiculo armazenamentoFotoVeiculo;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private VeiculoRepository veiculoRepository;

	@Autowired
	private PropriedadeVeiculoRepository propriedadeVeiculoRepository;

	@Autowired
	private TransferenciaVeiculoRepository transferenciaVeiculoRepository;

	@Autowired
	private RegistroVeiculoRepository registroVeiculoRepository;

	@MockitoBean
	private UsuarioAutenticadoService usuarioAutenticadoService;

	private Usuario solicitante;
	private Usuario destinatario;
	private Veiculo veiculo;
	private RegistroVeiculo registroHistorico;
	private TransferenciaVeiculo transferencia;

	@BeforeEach
	void prepararCenario() {
		String identificador = UUID.randomUUID().toString().replace("-", "");
		solicitante = persistirUsuario("Solicitante", "solicitante-" + identificador + "@teste.local");
		destinatario = persistirUsuario("Destinatário", "destinatario-" + identificador + "@teste.local");

		veiculo = new Veiculo();
		veiculo.setPlaca("T" + identificador.substring(0, 6).toUpperCase());
		veiculo.setMarca("Volkswagen");
		veiculo.setModelo("Polo");
		veiculo.setAno(2022);
		veiculo.setQuilometragemAtual(30_000);
		veiculo = veiculoRepository.saveAndFlush(veiculo);

		PropriedadeVeiculo propriedade = new PropriedadeVeiculo();
		propriedade.setUsuario(solicitante);
		propriedade.setVeiculo(veiculo);
		propriedade.setDataInicio(LocalDateTime.now().minusYears(1));
		propriedadeVeiculoRepository.saveAndFlush(propriedade);

		registroHistorico = new RegistroVeiculo();
		registroHistorico.setVeiculo(veiculo);
		registroHistorico.setUsuarioRegistrador(solicitante);
		registroHistorico.setTipo(TipoRegistro.MANUTENCAO);
		registroHistorico.setData(LocalDateTime.now().minusMonths(1));
		registroHistorico.setQuilometragem(29_000);
		registroHistorico.setValorTotal(250.0);
		registroHistorico.setOrigem(OrigemRegistro.PROPRIETARIO);
		registroHistorico.setStatus(StatusRegistroVeiculo.APROVADO);
		registroHistorico = registroVeiculoRepository.saveAndFlush(registroHistorico);

		transferencia = new TransferenciaVeiculo();
		transferencia.setVeiculo(veiculo);
		transferencia.setSolicitante(solicitante);
		transferencia.setDestinatario(destinatario);
		transferencia.setDataSolicitacao(LocalDateTime.now());
		transferencia.setStatus(StatusTransferencia.PENDENTE);
		transferencia = transferenciaVeiculoRepository.saveAndFlush(transferencia);

		when(usuarioAutenticadoService.getUsuario()).thenReturn(destinatario);
	}

	@AfterEach
	void limparCenario() {
		if (veiculo != null && veiculo.getId() != null) {
			veiculoRepository.findById(veiculo.getId()).ifPresent(veiculoPersistido -> {
				if (veiculoPersistido.getFotoArquivo() != null) {
					armazenamentoFotoVeiculo.remover(veiculoPersistido.getFotoArquivo());
					veiculoPersistido.setFotoArquivo(null);
					veiculoRepository.saveAndFlush(veiculoPersistido);
				}
			});
		}
		if (transferencia != null && transferencia.getId() != null) {
			transferenciaVeiculoRepository.deleteById(transferencia.getId());
		}
		if (registroHistorico != null && registroHistorico.getId() != null) {
			registroVeiculoRepository.deleteById(registroHistorico.getId());
		}
		if (veiculo != null && veiculo.getId() != null) {
			List<PropriedadeVeiculo> propriedades = propriedadeVeiculoRepository.findAll().stream()
					.filter(propriedade -> propriedade.getVeiculo().getId().equals(veiculo.getId()))
					.toList();
			propriedadeVeiculoRepository.deleteAll(propriedades);
			veiculoRepository.deleteById(veiculo.getId());
		}
		if (destinatario != null && destinatario.getId() != null) {
			usuarioRepository.deleteById(destinatario.getId());
		}
		if (solicitante != null && solicitante.getId() != null) {
			usuarioRepository.deleteById(solicitante.getId());
		}
	}

	@Test
	void deveAceitarPreservandoHistoricoETrocandoAsPermissoes() {
		TransferenciaVeiculoResponse resposta = transferenciaVeiculoService.aceitar(transferencia.getId());

		assertEquals(StatusTransferencia.ACEITA, resposta.getStatus());
		assertEquals("Volkswagen", resposta.getMarcaVeiculo());
		assertEquals("Polo", resposta.getModeloVeiculo());
		assertEquals(veiculo.getPlaca(), resposta.getPlacaVeiculo());
		assertEquals(veiculo.getId(), registroVeiculoRepository.findById(registroHistorico.getId())
				.orElseThrow().getVeiculo().getId());

		PropriedadeVeiculo propriedadeAtual = propriedadeVeiculoRepository
				.findByVeiculoIdAndDataFimIsNull(veiculo.getId()).orElseThrow();
		assertEquals(destinatario.getId(), propriedadeAtual.getUsuario().getId());
		assertEquals(2, propriedadeVeiculoRepository.findAll().stream()
				.filter(propriedade -> propriedade.getVeiculo().getId().equals(veiculo.getId()))
				.count());
		assertNotNull(propriedadeVeiculoRepository.findAll().stream()
				.filter(propriedade -> propriedade.getVeiculo().getId().equals(veiculo.getId()))
				.filter(propriedade -> propriedade.getUsuario().getId().equals(solicitante.getId()))
				.findFirst().orElseThrow().getDataFim());

		assertThrows(
				AcessoNegadoException.class,
				() -> autorizacaoVeiculoService.validarProprietarioAtual(veiculo.getId(), solicitante));
		assertEquals(destinatario.getId(), autorizacaoVeiculoService
				.validarProprietarioAtual(veiculo.getId(), destinatario).getUsuario().getId());
	}

	@Test
	void devePreservarFotoETransferirAcessoAoNovoProprietario() throws Exception {
		when(usuarioAutenticadoService.getUsuario()).thenReturn(solicitante);
		fotoVeiculoService.adicionarOuSubstituir(
				veiculo.getId(),
				new MockMultipartFile("foto", "foto.png", "image/png", criarImagemPng()));
		String arquivoAntesDaTransferencia = veiculoRepository.findById(veiculo.getId())
				.orElseThrow().getFotoArquivo();

		when(usuarioAutenticadoService.getUsuario()).thenReturn(destinatario);
		transferenciaVeiculoService.aceitar(transferencia.getId());

		assertEquals(arquivoAntesDaTransferencia,
				veiculoRepository.findById(veiculo.getId()).orElseThrow().getFotoArquivo());
		assertEquals("image/png", fotoVeiculoService.consultar(veiculo.getId()).tipoConteudo().toString());

		when(usuarioAutenticadoService.getUsuario()).thenReturn(solicitante);
		assertThrows(AcessoNegadoException.class, () -> fotoVeiculoService.consultar(veiculo.getId()));
	}

	@Test
	void somenteUmAceiteConcorrenteDeveAlterarAPropriedade() throws Exception {
		CountDownLatch requisicoesProntas = new CountDownLatch(2);
		CountDownLatch iniciar = new CountDownLatch(1);
		ExecutorService executor = Executors.newFixedThreadPool(2);

		Callable<Object> aceite = () -> {
			requisicoesProntas.countDown();
			iniciar.await(5, TimeUnit.SECONDS);
			try {
				return transferenciaVeiculoService.aceitar(transferencia.getId());
			}
			catch (RuntimeException exception) {
				return exception;
			}
		};

		try {
			Future<Object> primeiro = executor.submit(aceite);
			Future<Object> segundo = executor.submit(aceite);
			requisicoesProntas.await(5, TimeUnit.SECONDS);
			iniciar.countDown();

			List<Object> resultados = List.of(
					primeiro.get(10, TimeUnit.SECONDS),
					segundo.get(10, TimeUnit.SECONDS));

			assertEquals(1, resultados.stream().filter(TransferenciaVeiculoResponse.class::isInstance).count());
			Object falha = resultados.stream()
					.filter(RuntimeException.class::isInstance)
					.findFirst()
					.orElseThrow();
			assertInstanceOf(TransferenciaNaoEstaPendenteException.class, falha);
		}
		finally {
			executor.shutdownNow();
		}

		assertEquals(1, propriedadeVeiculoRepository.findByUsuarioIdAndDataFimIsNull(destinatario.getId()).size());
		assertEquals(0, propriedadeVeiculoRepository.findByUsuarioIdAndDataFimIsNull(solicitante.getId()).size());
	}

	private Usuario persistirUsuario(String nome, String email) {
		Usuario usuario = new Usuario();
		usuario.setNome(nome);
		usuario.setEmail(email);
		usuario.setSenhaHash("hash-de-teste");
		usuario.setTipoUsuario(TipoUsuario.PROPRIETARIO);
		usuario.setAtivo(true);
		return usuarioRepository.saveAndFlush(usuario);
	}

	private byte[] criarImagemPng() throws Exception {
		BufferedImage imagem = new BufferedImage(20, 20, BufferedImage.TYPE_INT_ARGB);
		ByteArrayOutputStream saida = new ByteArrayOutputStream();
		ImageIO.write(imagem, "png", saida);
		return saida.toByteArray();
	}
}
