package com.felipe.hubConnectApp.Config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

	/**
	 * Não há login de usuário nesta API: a autorização relevante é o token OAuth do
	 * HubSpot. Os endpoints da aplicação e o /error (usado pelo Spring para
	 * respostas de erro) precisam ser públicos; o restante é negado.
	 **/
	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		http
			.authorizeHttpRequests(auth -> auth
				.requestMatchers("/auth/**", "/contatos/**", "/webhook/**", "/error").permitAll()
				.requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
				.anyRequest().denyAll())
			.csrf(AbstractHttpConfigurer::disable);

		return http.build();
	}

}
