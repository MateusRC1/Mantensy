package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import br.com.mantensy.dto.HistoricoManutencoesEmpresaResponse;
import br.com.mantensy.entity.AutorizacaoOficina;
import br.com.mantensy.entity.Empresa;
import br.com.mantensy.entity.ItemRegistro;
import br.com.mantensy.entity.PropriedadeVeiculo;
import br.com.mantensy.entity.RegistroVeiculo;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.entity.Veiculo;
import br.com.mantensy.enums.OrigemRegistro;
import br.com.mantensy.enums.StatusRegistroVeiculo;
import br.com.mantensy.enums.TipoRegistro;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.repository.AutorizacaoOficinaRepository;
import br.com.mantensy.repository.EmpresaRepository;
import br.com.mantensy.repository.ItemRegistroRepository;
import br.com.mantensy.repository.PropriedadeVeiculoRepository;
import br.com.mantensy.repository.RegistroVeiculoRepository;
import br.com.mantensy.repository.UsuarioRepository;
import br.com.mantensy.repository.VeiculoRepository;

@SpringBootTest(properties = {
		"mantensy.jwt.secret=segredo-exclusivo-para-testes-0123456789",
		"mantensy.autorizacao-oficina.codigo-secret=segredo-exclusivo-para-testes-autorizacao"
})
@Transactional
class HistoricoManutencaoEmpresaIntegracaoTests {

	private static final String CODIGO = "K7M4P2XR";

	@Autowired
	private HistoricoManutencaoEmpresaService historicoService;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private EmpresaRepository empresaRepository;

	@Autowired
	private VeiculoRepository veiculoRepository;

	@Autowired
	private PropriedadeVeiculoRepository propriedadeVeiculoRepository;

	@Autowired
	private AutorizacaoOficinaRepository autorizacaoOficinaRepository;

	@Autowired
	private RegistroVeiculoRepository registroVeiculoRepository;

	@Autowired
	private ItemRegistroRepository itemRegistroRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private IdentificadorCodigoAutorizacao identificadorCodigoAutorizacao;

	@MockitoBean
	private UsuarioAutenticadoService usuarioAutenticadoService;

	private Usuario proprietario;
	private Usuario usuarioEmpresa;
	private Empresa empresa;
	private Veiculo veiculo;
	private AutorizacaoOficina autorizacao;

	@BeforeEach
	void prepararCenario() {
		String sufixo = UUID.randomUUID().toString().replace("-", "");
		proprietario = persistirUsuario(
				"Proprietário Histórico",
				"proprietario-" + sufixo + "@teste.local",
				TipoUsuario.PROPRIETARIO);
		usuarioEmpresa = persistirUsuario(
				"Empresa Histórico",
				"empresa-" + sufixo + "@teste.local",
				TipoUsuario.EMPRESA);

		empresa = new Empresa();
		empresa.setUsuario(usuarioEmpresa);
		empresa.setRazaoSocial("Oficina Histórico Ltda.");
		empresa.setNomeFantasia("Oficina Histórico");
		empresa.setCnpj(sufixo.substring(0, 14).replaceAll("[^0-9]", "1"));
		empresa = empresaRepository.saveAndFlush(empresa);

		veiculo = new Veiculo();
		veiculo.setPlaca("H" + sufixo.substring(0, 6).toUpperCase());
		veiculo.setMarca("Marca Histórico");
		veiculo.setModelo("Modelo Histórico");
		veiculo.setQuilometragemAtual(80_000);
		veiculo = veiculoRepository.saveAndFlush(veiculo);

		PropriedadeVeiculo propriedade = new PropriedadeVeiculo();
		propriedade.setUsuario(proprietario);
		propriedade.setVeiculo(veiculo);
		propriedade.setDataInicio(LocalDateTime.now().minusYears(1));
		propriedadeVeiculoRepository.saveAndFlush(propriedade);

		autorizacao = criarAutorizacao(veiculo, proprietario, CODIGO);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(usuarioEmpresa);
	}

	@Test
	void deveRetornarUltimosSeisAprovadosPermitidosOrdenadosPorDataEId() {
		LocalDateTime dataMaisRecente = LocalDateTime.of(2026, 11, 10, 19, 30);
		RegistroVeiculo mesmoHorarioPrimeiro = persistirRegistro(
				TipoRegistro.MANUTENCAO, StatusRegistroVeiculo.APROVADO,
				OrigemRegistro.PROPRIETARIO, dataMaisRecente, "Primeiro ID no empate");
		RegistroVeiculo mesmoHorarioSegundo = persistirRegistro(
				TipoRegistro.TROCA_OLEO, StatusRegistroVeiculo.APROVADO,
				OrigemRegistro.EMPRESA, dataMaisRecente, "Segundo ID no empate");
		persistirRegistro(TipoRegistro.MANUTENCAO, StatusRegistroVeiculo.APROVADO,
				OrigemRegistro.PROPRIETARIO, dataMaisRecente.minusDays(1), "Terceiro");
		persistirRegistro(TipoRegistro.TROCA_OLEO, StatusRegistroVeiculo.APROVADO,
				OrigemRegistro.EMPRESA, dataMaisRecente.minusDays(2), "Quarto");
		persistirRegistro(TipoRegistro.MANUTENCAO, StatusRegistroVeiculo.APROVADO,
				OrigemRegistro.PROPRIETARIO, dataMaisRecente.minusDays(3), "Quinto");
		persistirRegistro(TipoRegistro.TROCA_OLEO, StatusRegistroVeiculo.APROVADO,
				OrigemRegistro.EMPRESA, dataMaisRecente.minusDays(4), "Sexto");
		persistirRegistro(TipoRegistro.MANUTENCAO, StatusRegistroVeiculo.APROVADO,
				OrigemRegistro.PROPRIETARIO, dataMaisRecente.minusDays(5), "Fora do limite");
		persistirRegistro(TipoRegistro.ABASTECIMENTO, StatusRegistroVeiculo.APROVADO,
				OrigemRegistro.PROPRIETARIO, dataMaisRecente.plusDays(3), "Abastecimento excluído");
		persistirRegistro(TipoRegistro.MANUTENCAO, StatusRegistroVeiculo.PENDENTE_APROVACAO,
				OrigemRegistro.EMPRESA, dataMaisRecente.plusDays(2), "Pendente excluído");
		persistirRegistro(TipoRegistro.TROCA_OLEO, StatusRegistroVeiculo.RECUSADO,
				OrigemRegistro.EMPRESA, dataMaisRecente.plusDays(1), "Recusado excluído");

		HistoricoManutencoesEmpresaResponse response = historicoService.consultar(CODIGO);

		assertEquals(6, response.registros().size());
		assertEquals("Segundo ID no empate", response.registros().getFirst().itens().getFirst().nomeItem());
		assertEquals("Primeiro ID no empate", response.registros().get(1).itens().getFirst().nomeItem());
		assertEquals(List.of(
				TipoRegistro.TROCA_OLEO,
				TipoRegistro.MANUTENCAO,
				TipoRegistro.MANUTENCAO,
				TipoRegistro.TROCA_OLEO,
				TipoRegistro.MANUTENCAO,
				TipoRegistro.TROCA_OLEO),
				response.registros().stream().map(registro -> registro.tipo()).toList());
		assertEquals(2.0, response.registros().getFirst().itens().getFirst().quantidade());
		assertNull(autorizacaoOficinaRepository.findById(autorizacao.getId()).orElseThrow().getDataUtilizacao());
		assertNull(autorizacaoOficinaRepository.findById(autorizacao.getId()).orElseThrow().getEmpresaUtilizadora());
		assertEquals(mesmoHorarioPrimeiro.getData(), mesmoHorarioSegundo.getData());
	}

	@Test
	void deveRetornarListaVaziaEPermitirConsultasRepetidasPorEmpresasDiferentes() {
		Usuario segundaEmpresa = persistirUsuario(
				"Segunda Empresa",
				"segunda-" + UUID.randomUUID() + "@teste.local",
				TipoUsuario.EMPRESA);

		HistoricoManutencoesEmpresaResponse primeiraConsulta = historicoService.consultar(CODIGO);
		when(usuarioAutenticadoService.getUsuario()).thenReturn(segundaEmpresa);
		HistoricoManutencoesEmpresaResponse segundaConsulta = historicoService.consultar(CODIGO);

		assertEquals(List.of(), primeiraConsulta.registros());
		assertEquals(List.of(), segundaConsulta.registros());
		AutorizacaoOficina atualizada = autorizacaoOficinaRepository.findById(autorizacao.getId()).orElseThrow();
		assertNull(atualizada.getDataUtilizacao());
		assertNull(atualizada.getEmpresaUtilizadora());
	}

	private Usuario persistirUsuario(String nome, String email, TipoUsuario tipo) {
		Usuario usuario = new Usuario();
		usuario.setNome(nome);
		usuario.setEmail(email);
		usuario.setSenhaHash(passwordEncoder.encode("senha-teste"));
		usuario.setTipoUsuario(tipo);
		usuario.setAtivo(true);
		return usuarioRepository.saveAndFlush(usuario);
	}

	private AutorizacaoOficina criarAutorizacao(Veiculo veiculoAutorizado, Usuario gerador, String codigo) {
		AutorizacaoOficina novaAutorizacao = new AutorizacaoOficina();
		novaAutorizacao.setVeiculo(veiculoAutorizado);
		novaAutorizacao.setProprietarioGerador(gerador);
		novaAutorizacao.setCodigoHash(passwordEncoder.encode(codigo));
		novaAutorizacao.setCodigoIdentificador(identificadorCodigoAutorizacao.gerar(codigo));
		novaAutorizacao.setDataCriacao(LocalDateTime.now());
		novaAutorizacao.setDataExpiracao(LocalDateTime.now().plusMinutes(30));
		return autorizacaoOficinaRepository.saveAndFlush(novaAutorizacao);
	}

	private RegistroVeiculo persistirRegistro(
			TipoRegistro tipo,
			StatusRegistroVeiculo status,
			OrigemRegistro origem,
			LocalDateTime data,
			String nomeItem) {
		RegistroVeiculo registro = new RegistroVeiculo();
		registro.setVeiculo(veiculo);
		registro.setUsuarioRegistrador(origem == OrigemRegistro.EMPRESA ? usuarioEmpresa : proprietario);
		registro.setEmpresa(origem == OrigemRegistro.EMPRESA ? empresa : null);
		registro.setProprietarioNoEnvio(origem == OrigemRegistro.EMPRESA ? proprietario : null);
		registro.setTipo(tipo);
		registro.setData(data);
		registro.setQuilometragem(70_000);
		registro.setValorTotal(999.99);
		registro.setObservacao("Informação privada que não deve sair no DTO");
		registro.setOrigem(origem);
		registro.setStatus(status);
		registro = registroVeiculoRepository.saveAndFlush(registro);

		ItemRegistro item = new ItemRegistro();
		item.setRegistro(registro);
		item.setNomeItem(nomeItem);
		item.setQuantidade(nomeItem.startsWith("Segundo") ? 2.0 : 1.0);
		item.setValorUnitario(999.99);
		item.setIntervaloKm(10_000);
		itemRegistroRepository.saveAndFlush(item);
		return registro;
	}
}
