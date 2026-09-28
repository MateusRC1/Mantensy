package br.com.autocare.autocare.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import br.com.autocare.autocare.dto.RespostaTransferenciaRequest;
import br.com.autocare.autocare.dto.TransferenciaVeiculoRequest;
import br.com.autocare.autocare.dto.TransferenciaVeiculoResponse;
import br.com.autocare.autocare.entity.PropriedadeVeiculo;
import br.com.autocare.autocare.entity.TransferenciaVeiculo;
import br.com.autocare.autocare.entity.Usuario;
import br.com.autocare.autocare.entity.Veiculo;
import br.com.autocare.autocare.enums.StatusTransferencia;
import br.com.autocare.autocare.enums.TipoUsuario;
import br.com.autocare.autocare.exception.SenhaInvalidaException;
import br.com.autocare.autocare.exception.TransferenciaNaoEstaPendenteException;
import br.com.autocare.autocare.exception.TransferenciaPendenteJaExisteException;
import br.com.autocare.autocare.exception.UsuarioNaoAutorizadoNaTransferenciaException;
import br.com.autocare.autocare.exception.UsuarioNaoPodeRegistrarNoVeiculoException;
import br.com.autocare.autocare.repository.PropriedadeVeiculoRepository;
import br.com.autocare.autocare.repository.TransferenciaVeiculoRepository;
import br.com.autocare.autocare.repository.UsuarioRepository;
import br.com.autocare.autocare.repository.VeiculoRepository;

@ExtendWith(MockitoExtension.class)
class TransferenciaVeiculoServiceTests {

	@Mock
	private TransferenciaVeiculoRepository transferenciaVeiculoRepository;

	@Mock
	private PropriedadeVeiculoRepository propriedadeVeiculoRepository;

	@Mock
	private VeiculoRepository veiculoRepository;

	@Mock
	private UsuarioRepository usuarioRepository;

	@Mock
	private PasswordEncoder passwordEncoder;

	private TransferenciaVeiculoService transferenciaVeiculoService;

	@BeforeEach
	void configurar() {
		transferenciaVeiculoService = new TransferenciaVeiculoService(
				transferenciaVeiculoRepository,
				propriedadeVeiculoRepository,
				veiculoRepository,
				usuarioRepository,
				passwordEncoder);
	}

	@Test
	void deveSolicitarTransferenciaComSenhaValidaEProprietarioAtual() {
		Veiculo veiculo = criarVeiculo(10L);
		Usuario solicitante = criarUsuario(1L, "Solicitante", "solicitante@email.com", true);
		Usuario destinatario = criarUsuario(2L, "Destinatário", "destinatario@email.com", true);
		TransferenciaVeiculoRequest request = criarSolicitacao(veiculo, solicitante, destinatario);
		prepararSolicitacaoValida(veiculo, solicitante, destinatario, request);
		when(transferenciaVeiculoRepository.save(any(TransferenciaVeiculo.class)))
				.thenAnswer(invocacao -> {
					TransferenciaVeiculo transferencia = invocacao.getArgument(0);
					transferencia.setId(30L);
					return transferencia;
				});

		TransferenciaVeiculoResponse response = transferenciaVeiculoService.solicitar(request);

		assertEquals(30L, response.getId());
		assertEquals(StatusTransferencia.PENDENTE, response.getStatus());
		assertNull(response.getDataResposta());
		assertEquals(destinatario.getId(), response.getDestinatarioId());
		verify(passwordEncoder).matches("senha-confirmacao", solicitante.getSenhaHash());
		verify(propriedadeVeiculoRepository, never()).save(any());
	}

	@Test
	void deveImpedirSolicitacaoComSenhaInvalida() {
		Veiculo veiculo = criarVeiculo(10L);
		Usuario solicitante = criarUsuario(1L, "Solicitante", "solicitante@email.com", true);
		Usuario destinatario = criarUsuario(2L, "Destinatário", "destinatario@email.com", true);
		TransferenciaVeiculoRequest request = criarSolicitacao(veiculo, solicitante, destinatario);
		when(veiculoRepository.findById(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(usuarioRepository.findById(solicitante.getId())).thenReturn(Optional.of(solicitante));
		when(usuarioRepository.findByEmail(destinatario.getEmail())).thenReturn(Optional.of(destinatario));
		when(passwordEncoder.matches(request.getSenhaSolicitante(), solicitante.getSenhaHash()))
				.thenReturn(false);

		assertThrows(SenhaInvalidaException.class, () -> transferenciaVeiculoService.solicitar(request));
		verify(transferenciaVeiculoRepository, never()).save(any());
	}

	@Test
	void deveImpedirSegundaTransferenciaPendenteParaMesmoVeiculo() {
		Veiculo veiculo = criarVeiculo(10L);
		Usuario solicitante = criarUsuario(1L, "Solicitante", "solicitante@email.com", true);
		Usuario destinatario = criarUsuario(2L, "Destinatário", "destinatario@email.com", true);
		TransferenciaVeiculoRequest request = criarSolicitacao(veiculo, solicitante, destinatario);
		prepararSolicitacaoValida(veiculo, solicitante, destinatario, request);
		when(transferenciaVeiculoRepository.existsByVeiculoIdAndStatus(
				veiculo.getId(),
				StatusTransferencia.PENDENTE)).thenReturn(true);

		assertThrows(
				TransferenciaPendenteJaExisteException.class,
				() -> transferenciaVeiculoService.solicitar(request));
		verify(transferenciaVeiculoRepository, never()).save(any());
	}

	@Test
	void deveAceitarTransferenciaEPreservarHistoricoDePropriedade() {
		Veiculo veiculo = criarVeiculo(10L);
		Usuario solicitante = criarUsuario(1L, "Solicitante", "solicitante@email.com", true);
		Usuario destinatario = criarUsuario(2L, "Destinatário", "destinatario@email.com", true);
		TransferenciaVeiculo transferencia = criarTransferencia(
				30L,
				veiculo,
				solicitante,
				destinatario,
				StatusTransferencia.PENDENTE);
		PropriedadeVeiculo propriedadeAtual = criarPropriedade(solicitante, veiculo);
		RespostaTransferenciaRequest request = criarResposta(destinatario.getId());
		when(transferenciaVeiculoRepository.findById(transferencia.getId()))
				.thenReturn(Optional.of(transferencia));
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculo.getId()))
				.thenReturn(Optional.of(propriedadeAtual));
		when(transferenciaVeiculoRepository.save(transferencia)).thenReturn(transferencia);

		TransferenciaVeiculoResponse response = transferenciaVeiculoService
				.aceitar(transferencia.getId(), request);

		ArgumentCaptor<PropriedadeVeiculo> propriedadeCaptor =
				ArgumentCaptor.forClass(PropriedadeVeiculo.class);
		verify(propriedadeVeiculoRepository, times(2)).save(propriedadeCaptor.capture());
		List<PropriedadeVeiculo> propriedades = propriedadeCaptor.getAllValues();
		assertSame(propriedadeAtual, propriedades.get(0));
		assertNotNull(propriedadeAtual.getDataFim());
		assertSame(destinatario, propriedades.get(1).getUsuario());
		assertSame(veiculo, propriedades.get(1).getVeiculo());
		assertEquals(propriedadeAtual.getDataFim(), propriedades.get(1).getDataInicio());
		assertNull(propriedades.get(1).getDataFim());
		assertEquals(StatusTransferencia.ACEITA, response.getStatus());
		assertEquals(propriedadeAtual.getDataFim(), response.getDataResposta());
		verify(veiculoRepository, never()).save(any());
	}

	@Test
	void deveImpedirAlteracaoDeTransferenciaFinalizada() {
		Veiculo veiculo = criarVeiculo(10L);
		Usuario solicitante = criarUsuario(1L, "Solicitante", "solicitante@email.com", true);
		Usuario destinatario = criarUsuario(2L, "Destinatário", "destinatario@email.com", true);
		TransferenciaVeiculo transferencia = criarTransferencia(
				30L,
				veiculo,
				solicitante,
				destinatario,
				StatusTransferencia.RECUSADA);
		when(transferenciaVeiculoRepository.findById(transferencia.getId()))
				.thenReturn(Optional.of(transferencia));

		assertThrows(
				TransferenciaNaoEstaPendenteException.class,
				() -> transferenciaVeiculoService.aceitar(
						transferencia.getId(),
						criarResposta(destinatario.getId())));
		verify(propriedadeVeiculoRepository, never()).save(any());
	}

	@Test
	void deveImpedirAceiteQuandoDestinatarioEstiverInativo() {
		TransferenciaVeiculo transferencia = criarTransferenciaPendente();
		transferencia.getDestinatario().setAtivo(false);
		when(transferenciaVeiculoRepository.findById(transferencia.getId()))
				.thenReturn(Optional.of(transferencia));

		assertThrows(
				UsuarioNaoAutorizadoNaTransferenciaException.class,
				() -> transferenciaVeiculoService.aceitar(
						transferencia.getId(),
						criarResposta(transferencia.getDestinatario().getId())));
		verify(propriedadeVeiculoRepository, never()).save(any());
	}

	@Test
	void deveImpedirAceiteQuandoSolicitanteNaoForMaisProprietarioAtual() {
		TransferenciaVeiculo transferencia = criarTransferenciaPendente();
		Usuario outroProprietario = criarUsuario(3L, "Outro", "outro@email.com", true);
		PropriedadeVeiculo propriedadeAtual = criarPropriedade(
				outroProprietario,
				transferencia.getVeiculo());
		when(transferenciaVeiculoRepository.findById(transferencia.getId()))
				.thenReturn(Optional.of(transferencia));
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(
				transferencia.getVeiculo().getId())).thenReturn(Optional.of(propriedadeAtual));

		assertThrows(
				UsuarioNaoPodeRegistrarNoVeiculoException.class,
				() -> transferenciaVeiculoService.aceitar(
						transferencia.getId(),
						criarResposta(transferencia.getDestinatario().getId())));
		verify(propriedadeVeiculoRepository, never()).save(any());
		verify(transferenciaVeiculoRepository, never()).save(any());
	}

	@Test
	void deveRecusarTransferenciaComoDestinatario() {
		TransferenciaVeiculo transferencia = criarTransferenciaPendente();
		when(transferenciaVeiculoRepository.findById(transferencia.getId()))
				.thenReturn(Optional.of(transferencia));
		when(transferenciaVeiculoRepository.save(transferencia)).thenReturn(transferencia);

		TransferenciaVeiculoResponse response = transferenciaVeiculoService.recusar(
				transferencia.getId(),
				criarResposta(transferencia.getDestinatario().getId()));

		assertEquals(StatusTransferencia.RECUSADA, response.getStatus());
		assertNotNull(response.getDataResposta());
		verify(propriedadeVeiculoRepository, never()).save(any());
	}

	@Test
	void deveCancelarTransferenciaComoSolicitante() {
		TransferenciaVeiculo transferencia = criarTransferenciaPendente();
		when(transferenciaVeiculoRepository.findById(transferencia.getId()))
				.thenReturn(Optional.of(transferencia));
		when(transferenciaVeiculoRepository.save(transferencia)).thenReturn(transferencia);

		TransferenciaVeiculoResponse response = transferenciaVeiculoService.cancelar(
				transferencia.getId(),
				criarResposta(transferencia.getSolicitante().getId()));

		assertEquals(StatusTransferencia.CANCELADA, response.getStatus());
		assertNotNull(response.getDataResposta());
		verify(propriedadeVeiculoRepository, never()).save(any());
	}

	@Test
	void deveImpedirRecusaPorUsuarioQueNaoEhDestinatario() {
		TransferenciaVeiculo transferencia = criarTransferenciaPendente();
		when(transferenciaVeiculoRepository.findById(transferencia.getId()))
				.thenReturn(Optional.of(transferencia));

		assertThrows(
				UsuarioNaoAutorizadoNaTransferenciaException.class,
				() -> transferenciaVeiculoService.recusar(
						transferencia.getId(),
						criarResposta(99L)));
		verify(transferenciaVeiculoRepository, never()).save(any());
	}

	@Test
	void deveListarSomenteTransferenciasPendentesRecebidas() {
		TransferenciaVeiculo transferencia = criarTransferenciaPendente();
		Long destinatarioId = transferencia.getDestinatario().getId();
		when(usuarioRepository.findById(destinatarioId))
				.thenReturn(Optional.of(transferencia.getDestinatario()));
		when(transferenciaVeiculoRepository
				.findByDestinatarioIdAndStatusOrderByDataSolicitacaoDesc(
						destinatarioId,
						StatusTransferencia.PENDENTE))
				.thenReturn(List.of(transferencia));

		List<TransferenciaVeiculoResponse> response = transferenciaVeiculoService
				.listarPendentesPorDestinatario(destinatarioId);

		assertEquals(1, response.size());
		assertEquals(StatusTransferencia.PENDENTE, response.getFirst().getStatus());
		assertEquals(destinatarioId, response.getFirst().getDestinatarioId());
	}

	private void prepararSolicitacaoValida(
			Veiculo veiculo,
			Usuario solicitante,
			Usuario destinatario,
			TransferenciaVeiculoRequest request) {
		when(veiculoRepository.findById(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(usuarioRepository.findById(solicitante.getId())).thenReturn(Optional.of(solicitante));
		when(usuarioRepository.findByEmail(destinatario.getEmail())).thenReturn(Optional.of(destinatario));
		when(passwordEncoder.matches(request.getSenhaSolicitante(), solicitante.getSenhaHash()))
				.thenReturn(true);
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculo.getId()))
				.thenReturn(Optional.of(criarPropriedade(solicitante, veiculo)));
	}

	private TransferenciaVeiculoRequest criarSolicitacao(
			Veiculo veiculo,
			Usuario solicitante,
			Usuario destinatario) {
		TransferenciaVeiculoRequest request = new TransferenciaVeiculoRequest();
		request.setVeiculoId(veiculo.getId());
		request.setSolicitanteId(solicitante.getId());
		request.setEmailDestinatario(destinatario.getEmail());
		request.setSenhaSolicitante("senha-confirmacao");
		return request;
	}

	private RespostaTransferenciaRequest criarResposta(Long usuarioId) {
		RespostaTransferenciaRequest request = new RespostaTransferenciaRequest();
		request.setUsuarioId(usuarioId);
		return request;
	}

	private Veiculo criarVeiculo(Long id) {
		Veiculo veiculo = new Veiculo();
		veiculo.setId(id);
		veiculo.setPlaca("ABC1D23");
		return veiculo;
	}

	private Usuario criarUsuario(Long id, String nome, String email, boolean ativo) {
		Usuario usuario = new Usuario();
		usuario.setId(id);
		usuario.setNome(nome);
		usuario.setEmail(email);
		usuario.setSenhaHash("hash-" + id);
		usuario.setTipoUsuario(TipoUsuario.PROPRIETARIO);
		usuario.setAtivo(ativo);
		return usuario;
	}

	private PropriedadeVeiculo criarPropriedade(Usuario usuario, Veiculo veiculo) {
		PropriedadeVeiculo propriedade = new PropriedadeVeiculo();
		propriedade.setId(20L);
		propriedade.setUsuario(usuario);
		propriedade.setVeiculo(veiculo);
		propriedade.setDataInicio(LocalDateTime.now().minusYears(1));
		return propriedade;
	}

	private TransferenciaVeiculo criarTransferenciaPendente() {
		Veiculo veiculo = criarVeiculo(10L);
		Usuario solicitante = criarUsuario(1L, "Solicitante", "solicitante@email.com", true);
		Usuario destinatario = criarUsuario(2L, "Destinatário", "destinatario@email.com", true);
		return criarTransferencia(
				30L,
				veiculo,
				solicitante,
				destinatario,
				StatusTransferencia.PENDENTE);
	}

	private TransferenciaVeiculo criarTransferencia(
			Long id,
			Veiculo veiculo,
			Usuario solicitante,
			Usuario destinatario,
			StatusTransferencia status) {
		TransferenciaVeiculo transferencia = new TransferenciaVeiculo();
		transferencia.setId(id);
		transferencia.setVeiculo(veiculo);
		transferencia.setSolicitante(solicitante);
		transferencia.setDestinatario(destinatario);
		transferencia.setDataSolicitacao(LocalDateTime.now().minusDays(1));
		transferencia.setStatus(status);
		return transferencia;
	}
}
