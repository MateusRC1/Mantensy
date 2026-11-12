package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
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

import br.com.mantensy.dto.EncerramentoPropriedadeRequest;
import br.com.mantensy.entity.AutorizacaoOficina;
import br.com.mantensy.entity.PropriedadeVeiculo;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.entity.Veiculo;
import br.com.mantensy.enums.StatusRegistroVeiculo;
import br.com.mantensy.enums.StatusTransferencia;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.exception.AcessoNegadoException;
import br.com.mantensy.exception.PropriedadeAtualNaoEncontradaException;
import br.com.mantensy.exception.RegistroPendenteImpedeEncerramentoException;
import br.com.mantensy.exception.SenhaEncerramentoPropriedadeInvalidaException;
import br.com.mantensy.exception.TransferenciaPendenteImpedeEncerramentoException;
import br.com.mantensy.exception.UsuarioNaoAutenticadoException;
import br.com.mantensy.exception.VeiculoNaoEncontradoException;
import br.com.mantensy.repository.AutorizacaoOficinaRepository;
import br.com.mantensy.repository.PropriedadeVeiculoRepository;
import br.com.mantensy.repository.RegistroVeiculoRepository;
import br.com.mantensy.repository.TransferenciaVeiculoRepository;
import br.com.mantensy.repository.VeiculoRepository;

@ExtendWith(MockitoExtension.class)
class EncerramentoPropriedadeServiceTests {

	@Mock
	private VeiculoRepository veiculoRepository;

	@Mock
	private PropriedadeVeiculoRepository propriedadeVeiculoRepository;

	@Mock
	private TransferenciaVeiculoRepository transferenciaVeiculoRepository;

	@Mock
	private RegistroVeiculoRepository registroVeiculoRepository;

	@Mock
	private AutorizacaoOficinaRepository autorizacaoOficinaRepository;

	@Mock
	private UsuarioAutenticadoService usuarioAutenticadoService;

	@Mock
	private PasswordEncoder passwordEncoder;

	private EncerramentoPropriedadeService service;

	@BeforeEach
	void configurar() {
		service = new EncerramentoPropriedadeService(
				veiculoRepository,
				propriedadeVeiculoRepository,
				transferenciaVeiculoRepository,
				registroVeiculoRepository,
				autorizacaoOficinaRepository,
				usuarioAutenticadoService,
				passwordEncoder);
	}

	@Test
	void deveEncerrarPropriedadeERevogarAutorizacoesNaoUtilizadas() {
		Cenario cenario = prepararCenarioValido();
		AutorizacaoOficina autorizacao = new AutorizacaoOficina();
		when(autorizacaoOficinaRepository
				.findByVeiculoIdAndDataUtilizacaoIsNullAndDataRevogacaoIsNull(cenario.veiculo().getId()))
				.thenReturn(List.of(autorizacao));

		service.encerrar(cenario.veiculo().getId(), criarRequest());

		ArgumentCaptor<PropriedadeVeiculo> propriedadeCaptor =
				ArgumentCaptor.forClass(PropriedadeVeiculo.class);
		verify(propriedadeVeiculoRepository).save(propriedadeCaptor.capture());
		assertEquals(cenario.propriedade(), propriedadeCaptor.getValue());
		assertNotNull(cenario.propriedade().getDataFim());
		assertEquals(cenario.propriedade().getDataFim(), autorizacao.getDataRevogacao());
		verify(autorizacaoOficinaRepository).saveAllAndFlush(List.of(autorizacao));
		verify(veiculoRepository, never()).delete(any());
		verify(propriedadeVeiculoRepository, never()).delete(any());
	}

	@Test
	void deveRejeitarVeiculoInexistente() {
		when(veiculoRepository.findByIdParaAtualizacao(10L)).thenReturn(Optional.empty());

		assertThrows(VeiculoNaoEncontradoException.class, () -> service.encerrar(10L, criarRequest()));
		verify(propriedadeVeiculoRepository, never()).save(any());
	}

	@Test
	void deveRejeitarUsuarioQueNaoEhProprietarioAtual() {
		Veiculo veiculo = criarVeiculo();
		Usuario usuario = criarUsuario(1L, true);
		Usuario proprietarioAtual = criarUsuario(2L, true);
		when(veiculoRepository.findByIdParaAtualizacao(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuario);
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculo.getId()))
				.thenReturn(Optional.of(criarPropriedade(proprietarioAtual, veiculo)));

		assertThrows(AcessoNegadoException.class, () -> service.encerrar(veiculo.getId(), criarRequest()));
		verify(passwordEncoder, never()).matches(any(), any());
	}

	@Test
	void deveRejeitarSenhaIncorreta() {
		Cenario cenario = prepararCenarioBase();
		when(passwordEncoder.matches("senha-atual", cenario.usuario().getSenhaHash())).thenReturn(false);

		assertThrows(
				SenhaEncerramentoPropriedadeInvalidaException.class,
				() -> service.encerrar(cenario.veiculo().getId(), criarRequest()));
		verify(propriedadeVeiculoRepository, never()).save(any());
	}

	@Test
	void deveRejeitarUsuarioInativo() {
		Veiculo veiculo = criarVeiculo();
		Usuario usuario = criarUsuario(1L, false);
		when(veiculoRepository.findByIdParaAtualizacao(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuario);

		assertThrows(
				UsuarioNaoAutenticadoException.class,
				() -> service.encerrar(veiculo.getId(), criarRequest()));
		verify(propriedadeVeiculoRepository, never()).save(any());
	}

	@Test
	void deveRejeitarVeiculoSemPropriedadeAtual() {
		Veiculo veiculo = criarVeiculo();
		Usuario usuario = criarUsuario(1L, true);
		when(veiculoRepository.findByIdParaAtualizacao(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuario);
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculo.getId()))
				.thenReturn(Optional.empty());

		assertThrows(
				PropriedadeAtualNaoEncontradaException.class,
				() -> service.encerrar(veiculo.getId(), criarRequest()));
	}

	@Test
	void deveRejeitarTransferenciaPendente() {
		Cenario cenario = prepararCenarioComSenhaValida();
		when(transferenciaVeiculoRepository.existsByVeiculoIdAndStatus(
				cenario.veiculo().getId(), StatusTransferencia.PENDENTE)).thenReturn(true);

		assertThrows(
				TransferenciaPendenteImpedeEncerramentoException.class,
				() -> service.encerrar(cenario.veiculo().getId(), criarRequest()));
		verify(propriedadeVeiculoRepository, never()).save(any());
	}

	@Test
	void deveRejeitarRegistroEmpresarialPendente() {
		Cenario cenario = prepararCenarioComSenhaValida();
		when(registroVeiculoRepository.existsByVeiculoIdAndStatusAndProprietarioNoEnvioId(
				cenario.veiculo().getId(),
				StatusRegistroVeiculo.PENDENTE_APROVACAO,
				cenario.usuario().getId())).thenReturn(true);

		assertThrows(
				RegistroPendenteImpedeEncerramentoException.class,
				() -> service.encerrar(cenario.veiculo().getId(), criarRequest()));
		verify(propriedadeVeiculoRepository, never()).save(any());
	}

	private Cenario prepararCenarioValido() {
		Cenario cenario = prepararCenarioComSenhaValida();
		when(transferenciaVeiculoRepository.existsByVeiculoIdAndStatus(
				cenario.veiculo().getId(), StatusTransferencia.PENDENTE)).thenReturn(false);
		when(registroVeiculoRepository.existsByVeiculoIdAndStatusAndProprietarioNoEnvioId(
				cenario.veiculo().getId(),
				StatusRegistroVeiculo.PENDENTE_APROVACAO,
				cenario.usuario().getId())).thenReturn(false);
		return cenario;
	}

	private Cenario prepararCenarioComSenhaValida() {
		Cenario cenario = prepararCenarioBase();
		when(passwordEncoder.matches("senha-atual", cenario.usuario().getSenhaHash())).thenReturn(true);
		return cenario;
	}

	private Cenario prepararCenarioBase() {
		Veiculo veiculo = criarVeiculo();
		Usuario usuario = criarUsuario(1L, true);
		PropriedadeVeiculo propriedade = criarPropriedade(usuario, veiculo);
		when(veiculoRepository.findByIdParaAtualizacao(veiculo.getId())).thenReturn(Optional.of(veiculo));
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuario);
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(veiculo.getId()))
				.thenReturn(Optional.of(propriedade));
		return new Cenario(veiculo, usuario, propriedade);
	}

	private EncerramentoPropriedadeRequest criarRequest() {
		EncerramentoPropriedadeRequest request = new EncerramentoPropriedadeRequest();
		request.setSenhaAtual("senha-atual");
		return request;
	}

	private Veiculo criarVeiculo() {
		Veiculo veiculo = new Veiculo();
		veiculo.setId(10L);
		return veiculo;
	}

	private Usuario criarUsuario(Long id, boolean ativo) {
		Usuario usuario = new Usuario();
		usuario.setId(id);
		usuario.setAtivo(ativo);
		usuario.setTipoUsuario(TipoUsuario.PROPRIETARIO);
		usuario.setSenhaHash("hash-senha");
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

	private record Cenario(Veiculo veiculo, Usuario usuario, PropriedadeVeiculo propriedade) {
	}
}
