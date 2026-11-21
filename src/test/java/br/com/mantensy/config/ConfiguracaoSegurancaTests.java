package br.com.mantensy.config;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import br.com.mantensy.controller.AlertaController;
import br.com.mantensy.controller.AuthController;
import br.com.mantensy.controller.AutorizacaoOficinaController;
import br.com.mantensy.controller.CadastroPublicoController;
import br.com.mantensy.controller.EmpresaController;
import br.com.mantensy.controller.HealthController;
import br.com.mantensy.controller.IndicadorController;
import br.com.mantensy.controller.RegistroVeiculoController;
import br.com.mantensy.controller.TransferenciaVeiculoController;
import br.com.mantensy.controller.UsuarioController;
import br.com.mantensy.controller.VeiculoController;
import br.com.mantensy.dto.CadastroPublicoResponse;
import br.com.mantensy.dto.HistoricoManutencoesEmpresaResponse;
import br.com.mantensy.dto.ItemHistoricoManutencaoEmpresaResponse;
import br.com.mantensy.dto.LoginResponse;
import br.com.mantensy.dto.RegistroHistoricoManutencaoEmpresaResponse;
import br.com.mantensy.dto.RegistroVeiculoAprovacaoRequest;
import br.com.mantensy.dto.UsuarioAutenticadoResponse;
import br.com.mantensy.dto.UsuarioResponse;
import br.com.mantensy.dto.VeiculoResponse;
import br.com.mantensy.enums.TipoCombustivel;
import br.com.mantensy.enums.TipoRegistro;
import br.com.mantensy.enums.TipoUsuario;
import br.com.mantensy.exception.AlertaResolucaoDuplicadoException;
import br.com.mantensy.exception.EmailNaoVerificadoException;
import br.com.mantensy.exception.EmailConfirmacaoIndisponivelException;
import br.com.mantensy.exception.ItemResolucaoDuplicadoException;
import br.com.mantensy.exception.RegistroDesatualizadoException;
import br.com.mantensy.exception.SenhaAtualInvalidaException;
import br.com.mantensy.exception.SenhaEncerramentoPropriedadeInvalidaException;
import br.com.mantensy.exception.TransferenciaPendenteImpedeEncerramentoException;
import br.com.mantensy.service.AlertaService;
import br.com.mantensy.service.AuthService;
import br.com.mantensy.service.AutorizacaoOficinaService;
import br.com.mantensy.service.CadastroPublicoService;
import br.com.mantensy.service.EmpresaService;
import br.com.mantensy.service.EncerramentoPropriedadeService;
import br.com.mantensy.service.FotoVeiculoService;
import br.com.mantensy.service.HistoricoManutencaoEmpresaService;
import br.com.mantensy.service.IndicadorProprietarioService;
import br.com.mantensy.service.RegistroQuilometragemService;
import br.com.mantensy.service.RegistroVeiculoService;
import br.com.mantensy.service.ReenvioConfirmacaoEmailService;
import br.com.mantensy.service.TransferenciaVeiculoService;
import br.com.mantensy.service.TokenConfirmacaoEmailService;
import br.com.mantensy.service.UsuarioService;
import br.com.mantensy.service.VeiculoService;
import br.com.mantensy.service.ArmazenamentoFotoVeiculo.ConteudoFotoVeiculo;

@WebMvcTest(controllers = {
		AuthController.class,
			CadastroPublicoController.class,
		HealthController.class,
		UsuarioController.class,
		EmpresaController.class,
		VeiculoController.class,
		RegistroVeiculoController.class,
		AutorizacaoOficinaController.class,
		TransferenciaVeiculoController.class,
		AlertaController.class,
		IndicadorController.class
})
@Import({
		ConfiguracaoSeguranca.class,
		RespostaAutenticacaoEntryPoint.class,
		RespostaAcessoNegadoHandler.class
})
class ConfiguracaoSegurancaTests {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private AuthService authService;

	@MockitoBean
	private TokenConfirmacaoEmailService tokenConfirmacaoEmailService;

	@MockitoBean
	private ReenvioConfirmacaoEmailService reenvioConfirmacaoEmailService;

	@MockitoBean
	private CadastroPublicoService cadastroPublicoService;

	@MockitoBean
	private UsuarioService usuarioService;

	@MockitoBean
	private EmpresaService empresaService;

	@MockitoBean
	private VeiculoService veiculoService;

	@MockitoBean
	private EncerramentoPropriedadeService encerramentoPropriedadeService;

	@MockitoBean
	private RegistroQuilometragemService registroQuilometragemService;

	@MockitoBean
	private FotoVeiculoService fotoVeiculoService;

	@MockitoBean
	private RegistroVeiculoService registroVeiculoService;

	@MockitoBean
	private TransferenciaVeiculoService transferenciaVeiculoService;

	@MockitoBean
	private AlertaService alertaService;

	@MockitoBean
	private AutorizacaoOficinaService autorizacaoOficinaService;

	@MockitoBean
	private HistoricoManutencaoEmpresaService historicoManutencaoEmpresaService;

	@MockitoBean
	private IndicadorProprietarioService indicadorProprietarioService;

	@MockitoBean
	private JwtDecoder jwtDecoder;

	@Test
	void deveManterHealthPublico() throws Exception {
		mockMvc.perform(get("/api/health"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("OK"));
	}

	@Test
	void devePermitirCadastroPublicoSemToken() throws Exception {
		when(cadastroPublicoService.cadastrar(org.mockito.ArgumentMatchers.any()))
				.thenReturn(new CadastroPublicoResponse(
						new UsuarioResponse(
								1L,
								"Usuário Teste",
								"usuario@email.com",
								TipoUsuario.PROPRIETARIO,
								true),
						null));

		mockMvc.perform(post("/api/cadastros")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "nome": "Usuário Teste",
						  "email": " Usuario@Email.COM ",
						  "senha": "senha-segura",
						  "confirmacaoSenha": "senha-segura",
						  "tipoUsuario": "PROPRIETARIO"
						}
						"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.usuario.email").value("usuario@email.com"))
				.andExpect(jsonPath("$.usuario.tipoUsuario").value("PROPRIETARIO"))
				.andExpect(jsonPath("$.empresa").doesNotExist());
	}

	@Test
	void deveExigirAutenticacaoNoEndpointAntigoDeUsuario() throws Exception {
		mockMvc.perform(post("/api/usuarios")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "nome": "Usuário Teste",
						  "email": "usuario@email.com",
						  "senha": "senha-segura",
						  "tipoUsuario": "PROPRIETARIO"
						}
						"""))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void deveRejeitarAdminNoCadastroPublico() throws Exception {
		mockMvc.perform(post("/api/cadastros")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "nome": "Administrador",
						  "email": "admin@email.com",
						  "senha": "senha-segura",
						  "confirmacaoSenha": "senha-segura",
						  "tipoUsuario": "ADMIN"
						}
						"""))
				.andExpect(status().isBadRequest());
	}

	@Test
	void endpointAntigoDeveRejeitarCadastroEmpresarialMesmoComJwt() throws Exception {
		when(usuarioService.cadastrar(org.mockito.ArgumentMatchers.any()))
				.thenThrow(new br.com.mantensy.exception.TipoUsuarioCadastroNaoPermitidoException());

		mockMvc.perform(post("/api/usuarios")
				.with(jwtEmpresa())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "nome": "Empresa Incompleta",
						  "email": "empresa@email.com",
						  "senha": "senha-segura",
						  "tipoUsuario": "EMPRESA"
						}
						"""))
				.andExpect(status().isBadRequest());
	}

	@Test
	void devePermitirLoginSemToken() throws Exception {
		UsuarioAutenticadoResponse usuario = new UsuarioAutenticadoResponse(
				1L,
				"Usuário Teste",
				"usuario@email.com",
				TipoUsuario.PROPRIETARIO);
		when(authService.autenticar(org.mockito.ArgumentMatchers.any()))
				.thenReturn(new LoginResponse("token", "Bearer", 28800L, usuario));

		mockMvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "email": " Usuario@Email.COM ",
						  "senha": "senha-segura"
						}
						"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.tipoToken").value("Bearer"));
	}

	@Test
	void devePermitirConfirmacaoDeEmailSemTokenJwt() throws Exception {
		mockMvc.perform(post("/api/auth/confirmar-email")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"token\":\"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA\"}"))
				.andExpect(status().isNoContent());
	}

	@Test
	void deveRetornarConflitoAmigavelQuandoEmailNaoEstaMaisDisponivel() throws Exception {
		org.mockito.Mockito.doThrow(new EmailConfirmacaoIndisponivelException())
				.when(tokenConfirmacaoEmailService)
				.confirmar("AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA");

		mockMvc.perform(post("/api/auth/confirmar-email")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"token\":\"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.codigo").value("EMAIL_NAO_DISPONIVEL"))
				.andExpect(jsonPath("$.mensagem")
						.value("Este endereço de e-mail não está mais disponível."));
	}

	@Test
	void devePermitirReenvioSemJwtComRespostaGenerica() throws Exception {
		mockMvc.perform(post("/api/auth/reenviar-confirmacao")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"usuario@email.com\"}"))
				.andExpect(status().isAccepted())
				.andExpect(jsonPath("$.mensagem").value(
						"Se houver uma conta pendente de confirmação para este e-mail, uma nova mensagem será enviada."));
	}

	@Test
	void deveRetornarCodigoEstavelQuandoEmailNaoEstaVerificado() throws Exception {
		when(authService.autenticar(org.mockito.ArgumentMatchers.any()))
				.thenThrow(new EmailNaoVerificadoException());

		mockMvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"usuario@email.com\",\"senha\":\"senha-segura\"}"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.codigo").value("EMAIL_NAO_VERIFICADO"))
				.andExpect(jsonPath("$.mensagem").value("Seu e-mail ainda não foi confirmado."));
	}

	@Test
	void deveRetornarRespostaPadraoParaJsonInvalido() throws Exception {
		mockMvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\": \"usuario@email.com\", \"senha\":"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.mensagem").value("Corpo da requisição inválido."));
	}

	@Test
	void deveRetornarConflitoGenericoParaViolacaoDeIntegridade() throws Exception {
		when(veiculoService.cadastrar(org.mockito.ArgumentMatchers.any()))
				.thenThrow(new DataIntegrityViolationException("detalhe interno"));

		mockMvc.perform(post("/api/veiculos")
				.with(jwtProprietario())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "placa": "ABC1D23",
						  "marca": "Honda",
						  "modelo": "Civic",
						  "ano": 2022,
						  "tipoCombustivel": "FLEX",
						  "quilometragemAtual": 10000
						}
						"""))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.mensagem")
						.value("Não foi possível concluir a operação devido a um conflito nos dados."));
	}

	@Test
	void devePermitirCorsSomenteParaOrigemConfigurada() throws Exception {
		mockMvc.perform(options("/api/auth/me")
				.header("Origin", "http://localhost:5173")
				.header("Access-Control-Request-Method", "GET")
				.header("Access-Control-Request-Headers", "Authorization,Content-Type"))
				.andExpect(status().isOk())
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
						.header().string("Access-Control-Allow-Origin", "http://localhost:5173"));

		mockMvc.perform(options("/api/auth/me")
				.header("Origin", "https://origem-nao-configurada.example")
				.header("Access-Control-Request-Method", "GET"))
				.andExpect(status().isForbidden());
	}

	@Test
	void deveExigirTokenNasDemaisRotasDaApiERetornarJson() throws Exception {
		mockMvc.perform(get("/api/usuarios/1"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.status").value(401))
				.andExpect(jsonPath("$.erro").value("Não autorizado"))
				.andExpect(jsonPath("$.mensagem").value("Token ausente, inválido ou expirado."));
	}

	@Test
	void deveRetornarJsonParaBearerTokenInvalido() throws Exception {
		when(jwtDecoder.decode("token-invalido"))
				.thenThrow(new BadJwtException("Token inválido"));

		mockMvc.perform(get("/api/auth/me")
				.header("Authorization", "Bearer token-invalido"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.status").value(401))
				.andExpect(jsonPath("$.mensagem").value("Token ausente, inválido ou expirado."));
	}

	@Test
	void devePermitirMeComJwtAutenticado() throws Exception {
		UsuarioAutenticadoResponse usuario = new UsuarioAutenticadoResponse(
				1L,
				"Usuário Teste",
				"usuario@email.com",
				TipoUsuario.PROPRIETARIO);
		when(authService.buscarUsuarioAutenticado()).thenReturn(usuario);

		mockMvc.perform(get("/api/auth/me").with(jwt().jwt(token -> token.subject("1"))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(1))
				.andExpect(jsonPath("$.email").value("usuario@email.com"))
				.andExpect(jsonPath("$.tipoUsuario").value("PROPRIETARIO"));
	}

	@Test
	void devePermitirGestaoDaPropriaContaComJwt() throws Exception {
		mockMvc.perform(patch("/api/usuarios/me")
				.with(jwtProprietario())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "nome": "Novo Nome"
						}
						"""))
				.andExpect(status().isOk());

		mockMvc.perform(patch("/api/usuarios/me/email")
				.with(jwtProprietario())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "novoEmail": " Novo@Email.COM ",
						  "senhaAtual": "senha-atual"
						}
						"""))
				.andExpect(status().isOk());

		mockMvc.perform(patch("/api/usuarios/me/senha")
				.with(jwtProprietario())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "senhaAtual": "senha-atual",
						  "novaSenha": "nova-senha",
						  "confirmacaoNovaSenha": "nova-senha"
						}
						"""))
				.andExpect(status().isNoContent());
	}

	@Test
	void devePermitirEmpresaGerenciarSomenteOProprioUsuario() throws Exception {
		mockMvc.perform(patch("/api/usuarios/me")
				.with(jwtEmpresa())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "nome": "Responsável Atualizado",
						  "tipoUsuario": "PROPRIETARIO",
						  "ativo": false,
						  "usuarioId": 999
						}
						"""))
				.andExpect(status().isOk());

		mockMvc.perform(patch("/api/usuarios/me/email")
				.with(jwtEmpresa())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "novoEmail": "responsavel@empresa.com",
						  "senhaAtual": "senha-atual"
						}
						"""))
				.andExpect(status().isOk());

		mockMvc.perform(patch("/api/usuarios/me/senha")
				.with(jwtEmpresa())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "senhaAtual": "senha-atual",
						  "novaSenha": "nova-senha",
						  "confirmacaoNovaSenha": "nova-senha"
						}
						"""))
				.andExpect(status().isNoContent());

		mockMvc.perform(patch("/api/usuarios/999")
				.with(jwtEmpresa())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"nome\":\"Outro usuário\"}"))
				.andExpect(status().isNotFound());
	}

	@Test
	void deveValidarNomeDoPerfilNoContratoHttp() throws Exception {
		mockMvc.perform(patch("/api/usuarios/me")
				.with(jwtEmpresa())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"nome\":\"   \"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.campos.nome").value("O nome é obrigatório"));

		mockMvc.perform(patch("/api/usuarios/me")
				.with(jwtEmpresa())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"nome\":\"" + "a".repeat(256) + "\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.campos.nome")
						.value("O nome deve possuir no máximo 255 caracteres"));
	}

	@Test
	void deveValidarNovaSenhaETratarSenhaAtualInvalida() throws Exception {
		mockMvc.perform(patch("/api/usuarios/me/senha")
				.with(jwtProprietario())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "senhaAtual": "senha-atual",
						  "novaSenha": "12345",
						  "confirmacaoNovaSenha": "12345"
						}
						"""))
				.andExpect(status().isBadRequest());

		when(usuarioService.alterarEmail(org.mockito.ArgumentMatchers.any()))
				.thenThrow(new SenhaAtualInvalidaException());
		mockMvc.perform(patch("/api/usuarios/me/email")
				.with(jwtProprietario())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "novoEmail": "novo@email.com",
						  "senhaAtual": "incorreta"
						}
						"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.mensagem").value("Senha atual inválida."));
	}

	@Test
	void devePermitirEmpresaAtualizarSomenteSuaPropriaEmpresa() throws Exception {
		mockMvc.perform(patch("/api/empresas/me")
				.with(jwtEmpresa())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "razaoSocial": "Nova Razão Social Ltda",
						  "nomeFantasia": "Novo Nome",
						  "cnpj": "11.222.333/0001-81",
						  "telefone": "54999999999"
						}
						"""))
				.andExpect(status().isOk());

		mockMvc.perform(patch("/api/empresas/me")
				.with(jwtProprietario())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "razaoSocial": "Outra Empresa",
						  "nomeFantasia": "Outra",
						  "cnpj": "45.723.174/0001-10",
						  "telefone": "54988887777"
						}
						"""))
				.andExpect(status().isForbidden());
	}

	@Test
	void deveDisponibilizarRotasBaseadasNoUsuarioAutenticado() throws Exception {
		mockMvc.perform(get("/api/veiculos/meus").with(jwtProprietario()))
				.andExpect(status().isOk());

		mockMvc.perform(patch("/api/veiculos/10/encerrar-propriedade")
				.with(jwtProprietario())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "senhaAtual": "senha-atual"
						}
						"""))
				.andExpect(status().isNoContent());

		mockMvc.perform(get("/api/transferencias/pendentes/recebidas").with(jwtProprietario()))
				.andExpect(status().isOk());

		mockMvc.perform(get("/api/transferencias/pendentes/enviadas").with(jwtProprietario()))
				.andExpect(status().isOk());

		mockMvc.perform(get("/api/transferencias/enviadas").with(jwtProprietario()))
				.andExpect(status().isOk());

		mockMvc.perform(get("/api/alertas/meus").with(jwtProprietario()))
				.andExpect(status().isOk());

		mockMvc.perform(get("/api/registros/pendentes/meus").with(jwtProprietario()))
				.andExpect(status().isOk());

		mockMvc.perform(patch("/api/registros/15/aprovar")
				.with(jwtProprietario())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{}"))
				.andExpect(status().isOk());

		mockMvc.perform(patch("/api/registros/15/recusar").with(jwtProprietario()))
				.andExpect(status().isOk());

		mockMvc.perform(patch("/api/transferencias/15/aceitar").with(jwtProprietario()))
				.andExpect(status().isOk());
	}

	@Test
	void deveRestringirTransferenciasAoProprietario() throws Exception {
		mockMvc.perform(get("/api/transferencias/pendentes/recebidas").with(jwtEmpresa()))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/api/transferencias/pendentes/enviadas").with(jwtEmpresa()))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/api/transferencias/enviadas").with(jwtEmpresa()))
				.andExpect(status().isForbidden());

		mockMvc.perform(patch("/api/transferencias/15/aceitar").with(jwtEmpresa()))
				.andExpect(status().isForbidden());
	}

	@Test
	void deveProtegerEncerramentoDePropriedadeEValidarSenha() throws Exception {
		mockMvc.perform(patch("/api/veiculos/10/encerrar-propriedade")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "senhaAtual": "senha-atual"
						}
						"""))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(patch("/api/veiculos/10/encerrar-propriedade")
				.with(jwtEmpresa())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "senhaAtual": "senha-atual"
						}
						"""))
				.andExpect(status().isForbidden());

		mockMvc.perform(patch("/api/veiculos/10/encerrar-propriedade")
				.with(jwtProprietario())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "senhaAtual": ""
						}
						"""))
				.andExpect(status().isBadRequest());

		org.mockito.Mockito.doThrow(new SenhaEncerramentoPropriedadeInvalidaException())
				.when(encerramentoPropriedadeService)
				.encerrar(org.mockito.ArgumentMatchers.eq(10L), org.mockito.ArgumentMatchers.any());

		mockMvc.perform(patch("/api/veiculos/10/encerrar-propriedade")
				.with(jwtProprietario())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "senhaAtual": "incorreta"
						}
						"""))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.mensagem").value("Senha atual inválida."));
	}

	@Test
	void deveRetornarConflitoQuandoTransferenciaImpedirEncerramento() throws Exception {
		org.mockito.Mockito.doThrow(new TransferenciaPendenteImpedeEncerramentoException())
				.when(encerramentoPropriedadeService)
				.encerrar(org.mockito.ArgumentMatchers.eq(10L), org.mockito.ArgumentMatchers.any());

		mockMvc.perform(patch("/api/veiculos/10/encerrar-propriedade")
				.with(jwtProprietario())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "senhaAtual": "senha-atual"
						}
						"""))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.mensagem").value(
						"Existe uma transferência aguardando resposta. Cancele a solicitação antes de encerrar a propriedade."));
	}

	@Test
	void deveRestringirIndicadoresAoProprietario() throws Exception {
		mockMvc.perform(get("/api/indicadores/proprietario").with(jwtProprietario()))
				.andExpect(status().isOk());

		mockMvc.perform(get("/api/indicadores/proprietario").with(jwtEmpresa()))
				.andExpect(status().isForbidden());
	}

	@Test
	void deveRestringirDecisaoDeRegistroEmpresarialAoProprietario() throws Exception {
		mockMvc.perform(get("/api/registros/pendentes/meus").with(jwtEmpresa()))
				.andExpect(status().isForbidden());

		mockMvc.perform(patch("/api/registros/15/aprovar")
				.with(jwtEmpresa())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{}"))
				.andExpect(status().isForbidden());

		mockMvc.perform(patch("/api/registros/15/recusar").with(jwtEmpresa()))
				.andExpect(status().isForbidden());
	}

	@Test
	void deveRetornarConflitoQuandoRegistroNaoPodeMaisSerAprovado() throws Exception {
		when(registroVeiculoService.aprovar(
				org.mockito.ArgumentMatchers.eq(15L),
				any(RegistroVeiculoAprovacaoRequest.class)))
				.thenThrow(new RegistroDesatualizadoException());

		mockMvc.perform(patch("/api/registros/15/aprovar")
				.with(jwtProprietario())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.erro").value("Conflito"));
	}

	@Test
	void deveRetornarBadRequestQuandoAlertaSeRepeteNaAprovacao() throws Exception {
		when(registroVeiculoService.aprovar(
				org.mockito.ArgumentMatchers.eq(15L),
				any(RegistroVeiculoAprovacaoRequest.class)))
				.thenThrow(new AlertaResolucaoDuplicadoException());

		mockMvc.perform(patch("/api/registros/15/aprovar")
				.with(jwtProprietario())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"resolucoesAlertas":[
						  {"alertaId":10,"itemRegistroId":35},
						  {"alertaId":10,"itemRegistroId":36}
						]}
						"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.mensagem")
						.value("O mesmo alerta não pode ser associado a mais de um item."));
	}

	@Test
	void deveRetornarBadRequestQuandoItemSeRepeteNaAprovacao() throws Exception {
		when(registroVeiculoService.aprovar(
				org.mockito.ArgumentMatchers.eq(15L),
				any(RegistroVeiculoAprovacaoRequest.class)))
				.thenThrow(new ItemResolucaoDuplicadoException());

		mockMvc.perform(patch("/api/registros/15/aprovar")
				.with(jwtProprietario())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"resolucoesAlertas":[
						  {"alertaId":10,"itemRegistroId":35},
						  {"alertaId":11,"itemRegistroId":35}
						]}
						"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.mensagem")
						.value("Um item do registro pode resolver no máximo um alerta."));
	}

	@Test
	void deveRemoverRotasQueRecebiamIdDoProprioUsuario() throws Exception {
		mockMvc.perform(get("/api/veiculos/por-usuario/1").with(jwtProprietario()))
				.andExpect(status().isNotFound());

		mockMvc.perform(get("/api/transferencias/pendentes/por-destinatario/1").with(jwtProprietario()))
				.andExpect(status().isNotFound());

		mockMvc.perform(get("/api/alertas/por-proprietario/1").with(jwtProprietario()))
				.andExpect(status().isNotFound());
	}

	@Test
	void deveImpedirEmpresaDeCadastrarVeiculo() throws Exception {
		mockMvc.perform(post("/api/veiculos")
				.with(jwtEmpresa())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "placa": "ABC1D23",
						  "marca": "Honda",
						  "modelo": "Civic",
						  "ano": 2022,
						  "tipoCombustivel": "FLEX",
						  "quilometragemAtual": 10000
						}
						"""))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.mensagem")
						.value("Você não possui permissão para acessar este recurso."));
	}

	@Test
	void devePermitirSomenteProprietarioEditarVeiculo() throws Exception {
		when(veiculoService.atualizar(any(), any())).thenReturn(new VeiculoResponse(
				10L, "ABC1D23", "Honda", "Civic", 2022, 10000, TipoCombustivel.FLEX, 1L, false));
		String corpo = """
				{
				  "marca": "Honda",
				  "modelo": "Civic",
				  "placa": "ABC1D23",
				  "ano": 2022,
				  "tipoCombustivel": "FLEX"
				}
				""";

		mockMvc.perform(patch("/api/veiculos/10")
				.with(jwtProprietario())
				.contentType(MediaType.APPLICATION_JSON)
				.content(corpo))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(10))
				.andExpect(jsonPath("$.placa").value("ABC1D23"))
				.andExpect(jsonPath("$.tipoCombustivel").value("FLEX"))
				.andExpect(jsonPath("$.possuiFoto").value(false))
				.andExpect(jsonPath("$.fotoArquivo").doesNotExist());

		mockMvc.perform(patch("/api/veiculos/10")
				.with(jwtEmpresa())
				.contentType(MediaType.APPLICATION_JSON)
				.content(corpo))
				.andExpect(status().isForbidden());
	}

	@Test
	void devePermitirSomenteProprietarioAdicionarOuSubstituirFoto() throws Exception {
		MockMultipartFile foto = new MockMultipartFile(
				"foto", "foto.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[] {1, 2, 3});

		mockMvc.perform(multipart(HttpMethod.PUT, "/api/veiculos/10/foto")
				.file(foto)
				.with(jwtProprietario()))
				.andExpect(status().isNoContent());
		verify(fotoVeiculoService).adicionarOuSubstituir(any(), any());

		mockMvc.perform(multipart(HttpMethod.PUT, "/api/veiculos/10/foto")
				.file(foto)
				.with(jwtEmpresa()))
				.andExpect(status().isForbidden());

		mockMvc.perform(multipart(HttpMethod.PUT, "/api/veiculos/10/foto").file(foto))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void deveConsultarFotoProtegidaSemExporCaminhoFisico() throws Exception {
		when(fotoVeiculoService.consultar(10L))
				.thenReturn(new ConteudoFotoVeiculo(new byte[] {1, 2, 3}, MediaType.IMAGE_PNG));

		mockMvc.perform(get("/api/veiculos/10/foto").with(jwtProprietario()))
				.andExpect(status().isOk())
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
						.header().string("Content-Type", MediaType.IMAGE_PNG_VALUE))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
						.header().string("X-Content-Type-Options", "nosniff"))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
						.header().string("Content-Disposition", "inline; filename=\"foto-veiculo\""))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
						.content().bytes(new byte[] {1, 2, 3}));

		mockMvc.perform(get("/api/veiculos/10/foto").with(jwtEmpresa()))
				.andExpect(status().isForbidden());
	}

	@Test
	void devePermitirSomenteProprietarioRemoverFoto() throws Exception {
		mockMvc.perform(delete("/api/veiculos/10/foto").with(jwtProprietario()))
				.andExpect(status().isNoContent());
		verify(fotoVeiculoService).remover(10L);

		mockMvc.perform(delete("/api/veiculos/10/foto").with(jwtEmpresa()))
				.andExpect(status().isForbidden());
	}

	@Test
	void deveRejeitarCadastroDeVeiculoSemTipoCombustivel() throws Exception {
		mockMvc.perform(post("/api/veiculos")
				.with(jwtProprietario())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "placa": "ABC1D23",
						  "marca": "Honda",
						  "modelo": "Civic",
						  "ano": 2022,
						  "quilometragemAtual": 10000
						}
						"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.campos.tipoCombustivel")
						.value("O tipo de combustível é obrigatório"));
	}

	@Test
	void deveRejeitarTipoCombustivelInvalido() throws Exception {
		mockMvc.perform(post("/api/veiculos")
				.with(jwtProprietario())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "placa": "ABC1D23",
						  "marca": "Honda",
						  "modelo": "Civic",
						  "ano": 2022,
						  "tipoCombustivel": "ELETRICO",
						  "quilometragemAtual": 10000
						}
						"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.mensagem").value("Corpo da requisição inválido."));
	}

	@Test
	void deveImpedirProprietarioDeCadastrarEmpresa() throws Exception {
		mockMvc.perform(post("/api/empresas")
				.with(jwtProprietario())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "razaoSocial": "Mantensy Serviços Ltda",
						  "nomeFantasia": "Mantensy",
						  "cnpj": "11.222.333/0001-81"
						}
						"""))
				.andExpect(status().isForbidden());
	}

	@Test
	void deveRestringirHistoricoCompletoDoVeiculoAoProprietario() throws Exception {
		mockMvc.perform(get("/api/registros/por-veiculo/10").with(jwtEmpresa()))
				.andExpect(status().isForbidden());
	}

	@Test
	void devePermitirEmpresaConsultarSomenteSeusRegistrosEnviados() throws Exception {
		mockMvc.perform(get("/api/registros/enviados/minha-empresa").with(jwtEmpresa()))
				.andExpect(status().isOk());

		mockMvc.perform(get("/api/registros/enviados/minha-empresa")
				.param("status", "APROVADO")
				.with(jwtEmpresa()))
				.andExpect(status().isOk());

		mockMvc.perform(get("/api/registros/enviados/minha-empresa").with(jwtProprietario()))
				.andExpect(status().isForbidden());
	}

	@Test
	void deveRestringirGeracaoEValidacaoDeCodigoAoPerfilCorreto() throws Exception {
		mockMvc.perform(post("/api/veiculos/10/autorizacoes-oficina").with(jwtProprietario()))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/veiculos/10/autorizacoes-oficina").with(jwtEmpresa()))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/api/autorizacoes-oficina/validar")
				.with(jwtEmpresa())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"codigo\":\"K7M4P2XR\"}"))
				.andExpect(status().isOk());

		mockMvc.perform(post("/api/autorizacoes-oficina/validar")
				.with(jwtProprietario())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"codigo\":\"K7M4P2XR\"}"))
				.andExpect(status().isForbidden());
	}

	@Test
	void deveProtegerHistoricoAutorizadoERetornarSomenteCamposPermitidos() throws Exception {
		HistoricoManutencoesEmpresaResponse response = new HistoricoManutencoesEmpresaResponse(List.of(
				new RegistroHistoricoManutencaoEmpresaResponse(
						LocalDateTime.of(2026, 11, 10, 19, 30, 25),
						72_500,
						TipoRegistro.MANUTENCAO,
						List.of(new ItemHistoricoManutencaoEmpresaResponse("Pastilha de freio", 1.0)))));
		when(historicoManutencaoEmpresaService.consultar("K7M4P2XR")).thenReturn(response);

		mockMvc.perform(post("/api/autorizacoes-oficina/historico")
				.with(jwtEmpresa())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"codigo\":\"K7M4P2XR\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.registros.length()").value(1))
				.andExpect(jsonPath("$.registros[0].data").value("2026-11-10T19:30:25"))
				.andExpect(jsonPath("$.registros[0].quilometragem").value(72500))
				.andExpect(jsonPath("$.registros[0].tipo").value("MANUTENCAO"))
				.andExpect(jsonPath("$.registros[0].itens[0].nomeItem").value("Pastilha de freio"))
				.andExpect(jsonPath("$.registros[0].itens[0].quantidade").value(1.0))
				.andExpect(jsonPath("$.registros[0].id").doesNotExist())
				.andExpect(jsonPath("$.registros[0].valorTotal").doesNotExist())
				.andExpect(jsonPath("$.registros[0].empresa").doesNotExist())
				.andExpect(jsonPath("$.registros[0].origem").doesNotExist())
				.andExpect(jsonPath("$.registros[0].observacao").doesNotExist())
				.andExpect(jsonPath("$.registros[0].itens[0].id").doesNotExist())
				.andExpect(jsonPath("$.registros[0].itens[0].valorUnitario").doesNotExist())
				.andExpect(jsonPath("$.registros[0].itens[0].intervaloKm").doesNotExist());

		mockMvc.perform(post("/api/autorizacoes-oficina/historico")
				.with(jwtProprietario())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"codigo\":\"K7M4P2XR\"}"))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/api/autorizacoes-oficina/historico")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"codigo\":\"K7M4P2XR\"}"))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(post("/api/autorizacoes-oficina/historico")
				.with(jwtEmpresa())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"codigo\":\" \"}"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void deveRejeitarStatusDeRegistroInvalido() throws Exception {
		mockMvc.perform(get("/api/registros/enviados/minha-empresa")
				.param("status", "DESCONHECIDO")
				.with(jwtEmpresa()))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.mensagem")
						.value("O parâmetro 'status' possui um valor inválido."));
	}

	@Test
	void deveRemoverConsultasArbitrariasDeUsuarioEEmpresa() throws Exception {
		mockMvc.perform(get("/api/usuarios/1").with(jwtProprietario()))
				.andExpect(status().isNotFound());

		mockMvc.perform(get("/api/empresas/1").with(jwtEmpresa()))
				.andExpect(status().isNotFound());

		mockMvc.perform(get("/api/empresas/me").with(jwtEmpresa()))
				.andExpect(status().isOk());
	}

	private org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor
			jwtProprietario() {
		return jwt().authorities(new SimpleGrantedAuthority("ROLE_PROPRIETARIO"));
	}

	private org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor
			jwtEmpresa() {
		return jwt().authorities(new SimpleGrantedAuthority("ROLE_EMPRESA"));
	}
}
