package br.com.autocare.autocare.config;

import static org.springframework.security.config.Customizer.withDefaults;

import java.util.List;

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

import br.com.autocare.autocare.enums.TipoUsuario;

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
						.requestMatchers(HttpMethod.POST, "/api/usuarios", "/api/auth/login").permitAll()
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
}
