package br.com.autocare.autocare.config;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import br.com.autocare.autocare.controller.AlertaController;
import br.com.autocare.autocare.controller.AuthController;
import br.com.autocare.autocare.controller.HealthController;
import br.com.autocare.autocare.controller.TransferenciaVeiculoController;
import br.com.autocare.autocare.controller.UsuarioController;
import br.com.autocare.autocare.controller.VeiculoController;
import br.com.autocare.autocare.dto.LoginResponse;
import br.com.autocare.autocare.dto.UsuarioAutenticadoResponse;
import br.com.autocare.autocare.enums.TipoUsuario;
import br.com.autocare.autocare.service.AlertaService;
import br.com.autocare.autocare.service.AuthService;
import br.com.autocare.autocare.service.RegistroQuilometragemService;
import br.com.autocare.autocare.service.TransferenciaVeiculoService;
import br.com.autocare.autocare.service.UsuarioService;
import br.com.autocare.autocare.service.VeiculoService;

@WebMvcTest(controllers = {
		AuthController.class,
		HealthController.class,
		UsuarioController.class,
		VeiculoController.class,
		TransferenciaVeiculoController.class,
		AlertaController.class
})
@Import({ConfiguracaoSeguranca.class, RespostaAutenticacaoEntryPoint.class})
class ConfiguracaoSegurancaTests {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private AuthService authService;

	@MockitoBean
	private UsuarioService usuarioService;

	@MockitoBean
	private VeiculoService veiculoService;

	@MockitoBean
	private RegistroQuilometragemService registroQuilometragemService;

	@MockitoBean
	private TransferenciaVeiculoService transferenciaVeiculoService;

	@MockitoBean
	private AlertaService alertaService;

	@MockitoBean
	private JwtDecoder jwtDecoder;

	@Test
	void deveManterHealthPublico() throws Exception {
		mockMvc.perform(get("/api/health"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("OK"));
	}

	@Test
	void devePermitirCadastroDeUsuarioSemToken() throws Exception {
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
				.andExpect(status().isCreated());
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
						  "email": "usuario@email.com",
						  "senha": "senha-segura"
						}
						"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.tipoToken").value("Bearer"));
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
	void deveDisponibilizarRotasBaseadasNoUsuarioAutenticado() throws Exception {
		mockMvc.perform(get("/api/veiculos/meus").with(jwt()))
				.andExpect(status().isOk());

		mockMvc.perform(get("/api/transferencias/pendentes/recebidas").with(jwt()))
				.andExpect(status().isOk());

		mockMvc.perform(get("/api/alertas/meus").with(jwt()))
				.andExpect(status().isOk());

		mockMvc.perform(patch("/api/transferencias/15/aceitar").with(jwt()))
				.andExpect(status().isOk());
	}

	@Test
	void deveRemoverRotasQueRecebiamIdDoProprioUsuario() throws Exception {
		mockMvc.perform(get("/api/veiculos/por-usuario/1").with(jwt()))
				.andExpect(status().isNotFound());

		mockMvc.perform(get("/api/transferencias/pendentes/por-destinatario/1").with(jwt()))
				.andExpect(status().isNotFound());

		mockMvc.perform(get("/api/alertas/por-proprietario/1").with(jwt()))
				.andExpect(status().isNotFound());
	}
}
