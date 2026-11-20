package br.com.mantensy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.time.LocalDateTime;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.mantensy.entity.ItemRegistro;
import br.com.mantensy.entity.Notificacao;
import br.com.mantensy.entity.PropriedadeVeiculo;
import br.com.mantensy.entity.RegistroVeiculo;
import br.com.mantensy.entity.Usuario;
import br.com.mantensy.entity.Veiculo;
import br.com.mantensy.enums.CanalNotificacao;
import br.com.mantensy.enums.EventoNotificacao;
import br.com.mantensy.enums.OrigemRegistro;
import br.com.mantensy.enums.StatusNotificacao;
import br.com.mantensy.enums.StatusRegistroVeiculo;
import br.com.mantensy.enums.TipoRegistro;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.repository.AlertaRepository;
import br.com.mantensy.repository.ItemRegistroRepository;
import br.com.mantensy.repository.NotificacaoRepository;
import br.com.mantensy.repository.PropriedadeVeiculoRepository;
import br.com.mantensy.repository.RegistroVeiculoRepository;
import br.com.mantensy.repository.UsuarioRepository;
import br.com.mantensy.repository.VeiculoRepository;

@SpringBootTest
class AlertaNotificacaoIntegracaoTests {

	@Autowired
	private AlertaService alertaService;
	@Autowired
	private AlertaRepository alertaRepository;
	@Autowired
	private NotificacaoRepository notificacaoRepository;
	@Autowired
	private UsuarioRepository usuarioRepository;
	@Autowired
	private VeiculoRepository veiculoRepository;
	@Autowired
	private PropriedadeVeiculoRepository propriedadeVeiculoRepository;
	@Autowired
	private RegistroVeiculoRepository registroVeiculoRepository;
	@Autowired
	private ItemRegistroRepository itemRegistroRepository;
	@Autowired
	private PlatformTransactionManager transactionManager;

	@Test
	@Transactional
	void devePersistirAlertaENotificacaoNaMesmaTransacao() {
		long alertasAntes = alertaRepository.count();
		Cenario cenario = persistirCenario();

		alertaService.processarAlertasDoVeiculo(cenario.veiculoId());

		assertEquals(alertasAntes + 1, alertaRepository.count());
		Notificacao notificacao = notificacaoRepository
				.findByUsuarioDestinatarioId(cenario.usuarioId()).getFirst();
		assertEquals(EventoNotificacao.ALERTA_PROXIMO, notificacao.getEvento());
		assertEquals(CanalNotificacao.EMAIL, notificacao.getCanal());
		assertEquals(StatusNotificacao.PENDENTE, notificacao.getStatus());
		assertNotNull(notificacao.getAlerta());
	}

	@Test
	void rollbackDoProcessamentoNaoDeveDeixarAlertaOuNotificacao() {
		TransactionTemplate transacao = new TransactionTemplate(transactionManager);
		Cenario cenario = transacao.execute(status -> persistirCenario());
		long alertasAntes = alertaRepository.count();
		long notificacoesAntes = notificacaoRepository.count();
		try {
			transacao.executeWithoutResult(status -> {
				alertaService.processarAlertasDoVeiculo(cenario.veiculoId());
				status.setRollbackOnly();
			});

			assertEquals(alertasAntes, alertaRepository.count());
			assertEquals(notificacoesAntes, notificacaoRepository.count());
		}
		finally {
			transacao.executeWithoutResult(status -> removerCenario(cenario));
		}
	}

	private Cenario persistirCenario() {
		String sufixo = UUID.randomUUID().toString();
		Usuario usuario = new Usuario();
		usuario.setNome("Proprietário de teste");
		usuario.setEmail("alerta-" + sufixo + "@teste.local");
		usuario.setSenhaHash("hash-de-teste");
		usuario.setTipoUsuario(TipoUsuario.PROPRIETARIO);
		usuario.setAtivo(true);
		usuario.setEmailVerificado(true);
		usuario = usuarioRepository.saveAndFlush(usuario);

		Veiculo veiculo = new Veiculo();
		veiculo.setPlaca("T" + sufixo.replace("-", "").substring(0, 6).toUpperCase());
		veiculo.setMarca("Toyota");
		veiculo.setModelo("Corolla");
		veiculo.setQuilometragemAtual(59000);
		veiculo = veiculoRepository.saveAndFlush(veiculo);

		PropriedadeVeiculo propriedade = new PropriedadeVeiculo();
		propriedade.setUsuario(usuario);
		propriedade.setVeiculo(veiculo);
		propriedade.setDataInicio(LocalDateTime.now().minusDays(1));
		propriedade = propriedadeVeiculoRepository.saveAndFlush(propriedade);

		RegistroVeiculo registro = new RegistroVeiculo();
		registro.setVeiculo(veiculo);
		registro.setUsuarioRegistrador(usuario);
		registro.setTipo(TipoRegistro.MANUTENCAO);
		registro.setData(LocalDateTime.now().minusDays(1));
		registro.setQuilometragem(50000);
		registro.setValorTotal(0.0);
		registro.setOrigem(OrigemRegistro.PROPRIETARIO);
		registro.setStatus(StatusRegistroVeiculo.APROVADO);
		registro = registroVeiculoRepository.saveAndFlush(registro);

		ItemRegistro item = new ItemRegistro();
		item.setRegistro(registro);
		item.setNomeItem("Óleo do motor");
		item.setQuantidade(1.0);
		item.setValorUnitario(0.0);
		item.setQuilometragemLimite(60000);
		item = itemRegistroRepository.saveAndFlush(item);

		return new Cenario(
				usuario.getId(),
				veiculo.getId(),
				propriedade.getId(),
				registro.getId(),
				item.getId());
	}

	private void removerCenario(Cenario cenario) {
		itemRegistroRepository.deleteById(cenario.itemId());
		registroVeiculoRepository.deleteById(cenario.registroId());
		propriedadeVeiculoRepository.deleteById(cenario.propriedadeId());
		veiculoRepository.deleteById(cenario.veiculoId());
		usuarioRepository.deleteById(cenario.usuarioId());
	}

	private record Cenario(
			Long usuarioId,
			Long veiculoId,
			Long propriedadeId,
			Long registroId,
			Long itemId) {
	}
}
