package br.com.autocare.autocare.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import br.com.autocare.autocare.exception.RespostaErro;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.ObjectMapper;

@Component
public class RespostaAutenticacaoEntryPoint implements AuthenticationEntryPoint {

	private final ObjectMapper objectMapper;

	public RespostaAutenticacaoEntryPoint(ObjectMapper objectMapper) {
		this.objectMapper = objectMapper;
	}

	@Override
	public void commence(
			HttpServletRequest request,
			HttpServletResponse response,
			AuthenticationException authException) throws IOException, ServletException {
		HttpStatus status = HttpStatus.UNAUTHORIZED;
		RespostaErro respostaErro = new RespostaErro(
				status.value(),
				"Não autorizado",
				"Token ausente, inválido ou expirado.",
				Map.of());

		response.setStatus(status.value());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		objectMapper.writeValue(response.getOutputStream(), respostaErro);
	}
}
