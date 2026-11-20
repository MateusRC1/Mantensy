package br.com.mantensy.config;

import static org.springframework.security.config.Customizer.withDefaults;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import br.com.mantensy.enums.TipoUsuario;

@Configuration
@EnableMethodSecurity
public class ConfiguracaoSeguranca {

	@Bean
	public SecurityFilterChain securityFilterChain(
			HttpSecurity http,
			RespostaAutenticacaoEntryPoint respostaAutenticacaoEntryPoint,
			RespostaAcessoNegadoHandler respostaAcessoNegadoHandler,
			JwtAuthenticationConverter jwtAuthenticationConverter) throws Exception {
		http
				.csrf(AbstractHttpConfigurer::disable)
				.cors(withDefaults())
				.sessionManagement(session ->
						session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.formLogin(AbstractHttpConfigurer::disable)
				.httpBasic(AbstractHttpConfigurer::disable)
				.authorizeHttpRequests(autorizacao -> autorizacao
						.requestMatchers(HttpMethod.GET, "/api/health").permitAll()
							.requestMatchers(
									HttpMethod.POST,
									"/api/cadastros",
									"/api/auth/login",
									"/api/auth/confirmar-email",
									"/api/auth/reenviar-confirmacao").permitAll()
						.requestMatchers("/api/**").authenticated()
						.anyRequest().denyAll())
				.exceptionHandling(excecoes -> excecoes
						.authenticationEntryPoint(respostaAutenticacaoEntryPoint)
						.accessDeniedHandler(respostaAcessoNegadoHandler))
				.oauth2ResourceServer(resourceServer -> resourceServer
						.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter))
						.authenticationEntryPoint(respostaAutenticacaoEntryPoint));

		return http.build();
	}

	@Bean
	public JwtAuthenticationConverter jwtAuthenticationConverter() {
		JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
		converter.setJwtGrantedAuthoritiesConverter(jwt -> {
			String tipoUsuario = jwt.getClaimAsString("tipoUsuario");
			if (tipoUsuario == null) {
				return List.of();
			}

			try {
				TipoUsuario tipo = TipoUsuario.valueOf(tipoUsuario);
				return List.of(new SimpleGrantedAuthority("ROLE_" + tipo.name()));
			}
			catch (IllegalArgumentException exception) {
				return List.of();
			}
		});
		return converter;
	}

	@Bean
	public CorsConfigurationSource corsConfigurationSource(
			@Value("${mantensy.cors.allowed-origins:http://localhost:5173}") String allowedOrigins) {
		CorsConfiguration configuracao = new CorsConfiguration();
		configuracao.setAllowedOrigins(Arrays.stream(allowedOrigins.split(","))
				.map(String::trim)
				.filter(origem -> !origem.isBlank())
				.toList());
		configuracao.setAllowedMethods(List.of("GET", "POST", "PATCH", "PUT", "DELETE", "OPTIONS"));
		configuracao.setAllowedHeaders(List.of("Authorization", "Content-Type"));

		UrlBasedCorsConfigurationSource fonte = new UrlBasedCorsConfigurationSource();
		fonte.registerCorsConfiguration("/**", configuracao);
		return fonte;
	}
}
