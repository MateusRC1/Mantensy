package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import br.com.mantensy.entity.PropriedadeVeiculo;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.entity.Veiculo;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.exception.AcessoNegadoException;
import br.com.mantensy.exception.FalhaArmazenamentoFotoVeiculoException;
import br.com.mantensy.exception.FotoVeiculoNaoEncontradaException;
import br.com.mantensy.repository.PropriedadeVeiculoRepository;
import br.com.mantensy.repository.VeiculoRepository;
import br.com.mantensy.service.ArmazenamentoFotoVeiculo.ConteudoFotoVeiculo;

@ExtendWith(MockitoExtension.class)
class FotoVeiculoServiceTests {

	@Mock
	private VeiculoRepository veiculoRepository;

	@Mock
	private PropriedadeVeiculoRepository propriedadeVeiculoRepository;

	@Mock
	private UsuarioAutenticadoService usuarioAutenticadoService;

	@Mock
	private ArmazenamentoFotoVeiculo armazenamentoFotoVeiculo;

	private FotoVeiculoService service;
	private Usuario proprietario;
	private Veiculo veiculo;

	@BeforeEach
	void configurar() {
		service = new FotoVeiculoService(
				veiculoRepository,
				usuarioAutenticadoService,
				new AutorizacaoVeiculoService(propriedadeVeiculoRepository),
				armazenamentoFotoVeiculo);
		proprietario = usuario(1L, TipoUsuario.PROPRIETARIO);
		veiculo = new Veiculo();
		veiculo.setId(10L);
		prepararAutorizacao(proprietario);
	}

	@AfterEach
	void limparSincronizacao() {
		if (TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.clearSynchronization();
		}
	}

	@Test
	void deveAdicionarFotoComBloqueioPessimista() {
		MockMultipartFile foto = foto();
		when(armazenamentoFotoVeiculo.armazenar(foto)).thenReturn("00000000-0000-0000-0000-000000000001.jpg");

		service.adicionarOuSubstituir(10L, foto);

		assertEquals("00000000-0000-0000-0000-000000000001.jpg", veiculo.getFotoArquivo());
		verify(veiculoRepository).findByIdParaAtualizacao(10L);
		verify(veiculoRepository).saveAndFlush(veiculo);
	}

	@Test
	void deveExcluirFotoAnteriorSomenteAposCommitDaSubstituicao() {
		veiculo.setFotoArquivo("00000000-0000-0000-0000-000000000001.jpg");
		MockMultipartFile foto = foto();
		String nova = "00000000-0000-0000-0000-000000000002.png";
		when(armazenamentoFotoVeiculo.armazenar(foto)).thenReturn(nova);
		TransactionSynchronizationManager.initSynchronization();

		service.adicionarOuSubstituir(10L, foto);

		verify(armazenamentoFotoVeiculo, never())
				.remover("00000000-0000-0000-0000-000000000001.jpg");
		TransactionSynchronization sincronizacao = TransactionSynchronizationManager
				.getSynchronizations().getFirst();
		sincronizacao.afterCommit();
		sincronizacao.afterCompletion(TransactionSynchronization.STATUS_COMMITTED);
		verify(armazenamentoFotoVeiculo).remover("00000000-0000-0000-0000-000000000001.jpg");
		verify(armazenamentoFotoVeiculo, never()).remover(nova);
	}

	@Test
	void deveCompensarNovoArquivoQuandoPersistenciaFalha() {
		MockMultipartFile foto = foto();
		String nova = "00000000-0000-0000-0000-000000000003.jpg";
		when(armazenamentoFotoVeiculo.armazenar(foto)).thenReturn(nova);
		org.mockito.Mockito.doThrow(new DataIntegrityViolationException("falha"))
				.when(veiculoRepository).saveAndFlush(veiculo);

		assertThrows(DataIntegrityViolationException.class,
				() -> service.adicionarOuSubstituir(10L, foto));

		verify(armazenamentoFotoVeiculo).remover(nova);
	}

	@Test
	void deveManterBancoInalteradoQuandoArmazenamentoFalha() {
		MockMultipartFile foto = foto();
		when(armazenamentoFotoVeiculo.armazenar(foto))
				.thenThrow(new FalhaArmazenamentoFotoVeiculoException());

		assertThrows(FalhaArmazenamentoFotoVeiculoException.class,
				() -> service.adicionarOuSubstituir(10L, foto));

		assertNull(veiculo.getFotoArquivo());
		verify(veiculoRepository, never()).saveAndFlush(any());
	}

	@Test
	void deveCompensarNovoArquivoApenasNoRollbackTransacional() {
		MockMultipartFile foto = foto();
		String nova = "00000000-0000-0000-0000-000000000004.jpg";
		when(armazenamentoFotoVeiculo.armazenar(foto)).thenReturn(nova);
		TransactionSynchronizationManager.initSynchronization();

		service.adicionarOuSubstituir(10L, foto);
		TransactionSynchronization sincronizacao = TransactionSynchronizationManager
				.getSynchronizations().getFirst();
		sincronizacao.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);

		verify(armazenamentoFotoVeiculo).remover(nova);
	}

	@Test
	void deveRemoverReferenciaAntesDoArquivoFisico() {
		String arquivo = "00000000-0000-0000-0000-000000000005.png";
		veiculo.setFotoArquivo(arquivo);

		service.remover(10L);

		assertNull(veiculo.getFotoArquivo());
		InOrder ordem = inOrder(veiculoRepository, armazenamentoFotoVeiculo);
		ordem.verify(veiculoRepository).saveAndFlush(veiculo);
		ordem.verify(armazenamentoFotoVeiculo).remover(arquivo);
	}

	@Test
	void falhaAoExcluirArquivoObsoletoNaoDeveDesfazerReferenciaPersistida() {
		String arquivo = "00000000-0000-0000-0000-000000000007.png";
		veiculo.setFotoArquivo(arquivo);
		org.mockito.Mockito.doThrow(new FalhaArmazenamentoFotoVeiculoException())
				.when(armazenamentoFotoVeiculo).remover(arquivo);

		service.remover(10L);

		assertNull(veiculo.getFotoArquivo());
		verify(veiculoRepository).saveAndFlush(veiculo);
	}

	@Test
	void deveConsultarFotoDoProprietarioAtual() {
		String arquivo = "00000000-0000-0000-0000-000000000006.jpg";
		veiculo.setFotoArquivo(arquivo);
		when(armazenamentoFotoVeiculo.carregar(arquivo))
				.thenReturn(new ConteudoFotoVeiculo(new byte[] {1, 2, 3}, MediaType.IMAGE_JPEG));

		ConteudoFotoVeiculo conteudo = service.consultar(10L);

		assertArrayEquals(new byte[] {1, 2, 3}, conteudo.dados());
	}

	@Test
	void deveInformarQuandoVeiculoNaoPossuiFoto() {
		assertThrows(FotoVeiculoNaoEncontradaException.class, () -> service.consultar(10L));
	}

	@Test
	void deveNegarOutroProprietarioAntesDeArmazenar() {
		Usuario outro = usuario(2L, TipoUsuario.PROPRIETARIO);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(outro);

		assertThrows(AcessoNegadoException.class,
				() -> service.adicionarOuSubstituir(10L, foto()));
		verify(armazenamentoFotoVeiculo, never()).armazenar(any());
	}

	@Test
	void deveNegarEmpresaAntesDeBuscarOuArmazenar() {
		Usuario empresa = usuario(3L, TipoUsuario.EMPRESA);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(empresa);

		assertThrows(AcessoNegadoException.class,
				() -> service.adicionarOuSubstituir(10L, foto()));
		verify(armazenamentoFotoVeiculo, never()).armazenar(any());
	}

	private void prepararAutorizacao(Usuario usuario) {
		PropriedadeVeiculo propriedade = new PropriedadeVeiculo();
		propriedade.setUsuario(usuario);
		propriedade.setVeiculo(veiculo);
		lenient().when(usuarioAutenticadoService.getUsuario()).thenReturn(usuario);
		lenient().when(veiculoRepository.findByIdParaAtualizacao(10L)).thenReturn(Optional.of(veiculo));
		lenient().when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(10L))
				.thenReturn(Optional.of(propriedade));
	}

	private Usuario usuario(Long id, TipoUsuario tipo) {
		Usuario usuario = new Usuario();
		usuario.setId(id);
		usuario.setTipoUsuario(tipo);
		return usuario;
	}

	private MockMultipartFile foto() {
		return new MockMultipartFile("foto", "foto.jpg", "image/jpeg", new byte[] {1});
	}
}
