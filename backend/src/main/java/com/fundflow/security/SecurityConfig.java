package com.fundflow.security;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.CsrfConfigurer;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;

/** One demo user, who logs in with a password and is then remembered by a session cookie. */
@Configuration
public class SecurityConfig {

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		return http
				.authorizeHttpRequests(requests -> requests
						.requestMatchers("/actuator/health", "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**")
						.permitAll()
						.anyRequest().authenticated())
				// The React app needs status codes, not redirects to a login page
				.exceptionHandling(errors -> errors
						.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
				.formLogin(login -> login
						.loginProcessingUrl("/api/login")
						.successHandler((request, response, user) -> response
								.setStatus(HttpServletResponse.SC_NO_CONTENT))
						.failureHandler((request, response, error) -> response
								.setStatus(HttpServletResponse.SC_UNAUTHORIZED)))
				.logout(logout -> logout
						.logoutUrl("/api/logout")
						.logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
				// Stops other websites from sending requests with the user's cookie. The React app reads a
				// token from the XSRF-TOKEN cookie and sends it back as a header, which other sites cannot do.
				.csrf(CsrfConfigurer::spa)
				.build();
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return PasswordEncoderFactories.createDelegatingPasswordEncoder();
	}

	@Bean
	UserDetailsService demoUser(PasswordEncoder encoder, @Value("${fundflow.demo.username}") String username,
			@Value("${fundflow.demo.password}") String password) {
		return new InMemoryUserDetailsManager(
				User.withUsername(username).password(encoder.encode(password)).build());
	}

}
