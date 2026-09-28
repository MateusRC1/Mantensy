package br.com.autocare.autocare.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.autocare.autocare.dto.VeiculoCadastroRequest;
import br.com.autocare.autocare.entity.PropriedadeVeiculo;
import br.com.autocare.autocare.entity.Usuario;
import br.com.autocare.autocare.entity.Veiculo;
import br.com.autocare.autocare.enums.TipoUsuario;
import br.com.autocare.autocare.repository.PropriedadeVeiculoRepository;
import br.com.autocare.autocare.repository.UsuarioRepository;
import br.com.autocare.autocare.repository.VeiculoRepository;

@ExtendWith(MockitoExtension.class)
class VeiculoServiceTests {

	@Mock
	private VeiculoRepository veiculoRepository;

	@Mock
	private PropriedadeVeiculoRepository propriedadeVeiculoRepository;

	@Mock
	private UsuarioRepository usuarioRepository;

	@Mock
	private RegistroQuilometragemService registroQuilometragemService;

	private VeiculoService veiculoService;

	@BeforeEach
	void configurar() {
		veiculoService = new VeiculoService(
				veiculoRepository,
				propriedadeVeiculoRepository,
				usuarioRepository,
				registroQuilometragemService);
	}

	@Test
	void deveCriarHistoricoInicialAoCadastrarVeiculo() {
		Usuario proprietario = new Usuario();
		proprietario.setId(1L);
		proprietario.setTipoUsuario(TipoUsuario.PROPRIETARIO);
		VeiculoCadastroRequest request = criarRequest(proprietario.getId());

		when(usuarioRepository.findById(proprietario.getId())).thenReturn(Optional.of(proprietario));
		when(veiculoRepository.existsByPlaca("ABC1D23")).thenReturn(false);
		when(veiculoRepository.save(any(Veiculo.class))).thenAnswer(invocacao -> {
			Veiculo veiculo = invocacao.getArgument(0);
			veiculo.setId(10L);
			return veiculo;
		});

		veiculoService.cadastrar(request);

		ArgumentCaptor<Veiculo> veiculoCaptor = ArgumentCaptor.forClass(Veiculo.class);
		verify(registroQuilometragemService).registrarInicial(veiculoCaptor.capture());
		assertEquals(10L, veiculoCaptor.getValue().getId());
		assertEquals(12345, veiculoCaptor.getValue().getQuilometragemAtual());

		ArgumentCaptor<PropriedadeVeiculo> propriedadeCaptor = ArgumentCaptor.forClass(PropriedadeVeiculo.class);
		verify(propriedadeVeiculoRepository).save(propriedadeCaptor.capture());
		assertEquals(proprietario, propriedadeCaptor.getValue().getUsuario());
		assertEquals(veiculoCaptor.getValue(), propriedadeCaptor.getValue().getVeiculo());
	}

	private VeiculoCadastroRequest criarRequest(Long proprietarioId) {
		VeiculoCadastroRequest request = new VeiculoCadastroRequest();
		request.setProprietarioId(proprietarioId);
		request.setPlaca("abc-1d23");
		request.setMarca("Honda");
		request.setModelo("Civic");
		request.setAno(2022);
		request.setQuilometragemAtual(12345);
		return request;
	}
}
