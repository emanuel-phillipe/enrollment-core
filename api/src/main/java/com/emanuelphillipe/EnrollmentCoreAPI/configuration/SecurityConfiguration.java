package com.emanuelphillipe.EnrollmentCoreAPI.configuration;

import com.emanuelphillipe.EnrollmentCoreAPI.model.Usuario;
import com.emanuelphillipe.EnrollmentCoreAPI.service.AuthService;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.*;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.*;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
public class SecurityConfiguration {

  @Bean
  SecurityFilterChain security(
    HttpSecurity http,
    AuthService auth,
    @Value("${app.cors-origins:http://localhost:3000}") String origins
  ) throws Exception {
    OncePerRequestFilter bearer = new OncePerRequestFilter() {
      @Override
      protected void doFilterInternal(
        HttpServletRequest req,
        HttpServletResponse res,
        FilterChain chain
      ) throws ServletException, IOException {
        String h = req.getHeader("Authorization");
        if (h != null && h.startsWith("Bearer ")) {
          Usuario u = auth.authenticate(h.substring(7));
          if (u != null) SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken(
              u,
              null,
              List.of(new SimpleGrantedAuthority("ROLE_" + u.getTipo()))
            )
          );
        }
        chain.doFilter(req, res);
      }
    };
    return http
      .csrf(c -> c.disable()) // Only explicit Bearer headers; no authentication cookies.
      .cors(c ->
        c.configurationSource(req -> {
          CorsConfiguration config = new CorsConfiguration();
          config.setAllowedOrigins(List.of(origins.split(",")));
          config.setAllowedMethods(
            List.of("GET", "POST", "PUT", "DELETE", "OPTIONS")
          );
          config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
          return config;
        })
      )
      .sessionManagement(s ->
        s.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
      )
      .authorizeHttpRequests(a ->
        a
          .requestMatchers("/api/auth/login")
          .permitAll()
          .requestMatchers("/api/admin/**")
          .hasRole("ADMINISTRATIVO")
          .requestMatchers("/api/aluno/**")
          .hasRole("ALUNO")
          .requestMatchers("/api/professor/**")
          .hasRole("PROFESSOR")
          .anyRequest()
          .authenticated()
      )
      .exceptionHandling(e ->
        e
          .authenticationEntryPoint((req, res, ex) ->
            json(res, 401, "Faça login para continuar.")
          )
          .accessDeniedHandler((req, res, ex) ->
            json(res, 403, "Seu perfil não permite esta operação.")
          )
      )
      .addFilterBefore(bearer, UsernamePasswordAuthenticationFilter.class)
      .build();
  }

  private static void json(
    HttpServletResponse res,
    int status,
    String message
  ) throws IOException {
    res.setStatus(status);
    res.setContentType("application/json;charset=UTF-8");
    res.getWriter().write("{\"message\":\"" + message + "\"}");
  }
}
