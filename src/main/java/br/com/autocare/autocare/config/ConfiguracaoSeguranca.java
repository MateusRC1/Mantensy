package br.com.autocare.autocare.config;

import static org.springframework.security.config.Customizer.withDefaults;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class ConfiguracaoSeguranca {

	@Bean
	public SecurityFilterChain securityFilterChain(
			HttpSecurity http,
			RespostaAutenticacaoEntryPoint respostaAutenticacaoEntryPoint) throws Exception {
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
						.authenticationEntryPoint(respostaAutenticacaoEntryPoint))
				.oauth2ResourceServer(resourceServer -> resourceServer
						.jwt(withDefaults())
						.authenticationEntryPoint(respostaAutenticacaoEntryPoint));

		return http.build();
	}
}
