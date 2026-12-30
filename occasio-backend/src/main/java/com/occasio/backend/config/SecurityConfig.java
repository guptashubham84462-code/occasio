package com.occasio.backend.config;

import com.occasio.backend.security.AccessDeniedHandlerImpl;
import com.occasio.backend.security.AuthenticationEntryPointImpl;
import com.occasio.backend.security.CustomUserDetailsService;
import com.occasio.backend.security.JwtAuthenticationFilter;
import com.occasio.backend.security.RateLimitFilter;
import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class SecurityConfig {
  @Bean
  PasswordEncoder encoder() {
    return new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder(12);
  }

  @Bean
  SecurityFilterChain chain(HttpSecurity http, CustomUserDetailsService users,
      UrlBasedCorsConfigurationSource corsConfigurationSource) throws Exception {
    return http.cors(cors -> cors.configurationSource(corsConfigurationSource))
        .csrf(c -> c.disable())
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .exceptionHandling(
            e ->
                e.authenticationEntryPoint(new AuthenticationEntryPointImpl())
                    .accessDeniedHandler(new AccessDeniedHandlerImpl()))
        .authorizeHttpRequests(
            a ->
                a.dispatcherTypeMatchers(DispatcherType.ERROR)
                    .permitAll()
                    .requestMatchers(
                        HttpMethod.GET,
                        "/events",
                        "/actuator/health",
                        "/swagger-ui/**",
                        "/swagger-ui.html",
                        "/v3/api-docs/**")
                    .permitAll()
                    .requestMatchers(
                        HttpMethod.POST,
                        "/auth/login",
                        "/auth/admin/login",
                        "/auth/register",
                        "/auth/verify-otp",
                        "/auth/resend-otp",
                        "/auth/forgot-password",
                        "/auth/reset-password",
                        "/auth/refresh",
                        "/payments/webhook")
                    .permitAll()
                    .requestMatchers("/participant/**")
                    .hasRole("PARTICIPANT")
                    .requestMatchers("/organizer/**")
                    .hasRole("ORGANIZER")
                    .requestMatchers("/admin/**")
                    .hasRole("ADMIN")
                    .anyRequest()
                    .authenticated())
        .addFilterBefore(new RateLimitFilter(), UsernamePasswordAuthenticationFilter.class)
        .addFilterBefore(
            new JwtAuthenticationFilter(users), UsernamePasswordAuthenticationFilter.class)
        .build();
  }
}
