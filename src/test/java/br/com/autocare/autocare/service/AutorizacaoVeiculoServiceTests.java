package br.com.autocare.autocare.service;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.autocare.autocare.entity.PropriedadeVeiculo;
import br.com.autocare.autocare.entity.Usuario;
import br.com.autocare.autocare.entity.Veiculo;
import br.com.autocare.autocare.enums.TipoUsuario;
import br.com.autocare.autocare.exception.AcessoNegadoException;
import br.com.autocare.autocare.repository.PropriedadeVeiculoRepository;

@ExtendWith(MockitoExtension.class)
class AutorizacaoVeiculoServiceTests {

	@Mock
	private PropriedadeVeiculoRepository propriedadeVeiculoRepository;

	private AutorizacaoVeiculoService autorizacaoVeiculoService;

	@BeforeEach
	void configurar() {
		autorizacaoVeiculoService = new AutorizacaoVeiculoService(propriedadeVeiculoRepository);
	}

	@Test
	void devePermitirAcessoAoProprietarioAtual() {
		Usuario proprietario = criarProprietario(1L);
		PropriedadeVeiculo propriedadeAtual = criarPropriedade(proprietario, null);
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(10L))
				.thenReturn(Optional.of(propriedadeAtual));

		PropriedadeVeiculo resultado = autorizacaoVeiculoService
				.validarProprietarioAtual(10L, proprietario);

		assertSame(propriedadeAtual, resultado);
	}

	@Test
	void deveNegarAcessoAoProprietarioDeOutroVeiculo() {
		Usuario usuarioAutenticado = criarProprietario(1L);
		Usuario proprietarioAtual = criarProprietario(2L);
		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(10L))
				.thenReturn(Optional.of(criarPropriedade(proprietarioAtual, null)));

		assertThrows(
				AcessoNegadoException.class,
				() -> autorizacaoVeiculoService.validarProprietarioAtual(10L, usuarioAutenticado));
	}

	@Test
	void deveNegarAcessoAoAntigoProprietarioAposTransferencia() {
		Usuario antigoProprietario = criarProprietario(1L);
		Usuario novoProprietario = criarProprietario(2L);
		PropriedadeVeiculo propriedadeAntiga = criarPropriedade(
				antigoProprietario,
				LocalDateTime.now().minusDays(1));
		PropriedadeVeiculo propriedadeAtual = criarPropriedade(novoProprietario, null);

		when(propriedadeVeiculoRepository.findByVeiculoIdAndDataFimIsNull(10L))
				.thenReturn(Optional.of(propriedadeAtual));

		assertThrows(
				AcessoNegadoException.class,
				() -> autorizacaoVeiculoService.validarProprietarioAtual(10L, propriedadeAntiga.getUsuario()));
		assertSame(
				propriedadeAtual,
				autorizacaoVeiculoService.validarProprietarioAtual(10L, novoProprietario));
	}

	private Usuario criarProprietario(Long id) {
		Usuario usuario = new Usuario();
		usuario.setId(id);
		usuario.setTipoUsuario(TipoUsuario.PROPRIETARIO);
		return usuario;
	}

	private PropriedadeVeiculo criarPropriedade(Usuario usuario, LocalDateTime dataFim) {
		Veiculo veiculo = new Veiculo();
		veiculo.setId(10L);

		PropriedadeVeiculo propriedade = new PropriedadeVeiculo();
		propriedade.setUsuario(usuario);
		propriedade.setVeiculo(veiculo);
		propriedade.setDataFim(dataFim);
		return propriedade;
	}
}
