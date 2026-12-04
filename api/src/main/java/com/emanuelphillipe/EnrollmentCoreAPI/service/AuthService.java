package com.emanuelphillipe.EnrollmentCoreAPI.service;

import static org.springframework.http.HttpStatus.UNAUTHORIZED;

import com.emanuelphillipe.EnrollmentCoreAPI.model.*;
import com.emanuelphillipe.EnrollmentCoreAPI.repository.UsuarioRepository;
import java.security.*;
import java.time.Instant;
import java.util.*;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

  private final UsuarioRepository usuarios;
  private final PasswordEncoder encoder;
  private final MongoTemplate mongo;
  private final String dummy;

  public AuthService(
    UsuarioRepository usuarios,
    PasswordEncoder encoder,
    MongoTemplate mongo
  ) {
    this.usuarios = usuarios;
    this.encoder = encoder;
    this.mongo = mongo;
    dummy = encoder.encode(UUID.randomUUID().toString());
  }

  public record LoginResult(String token, Usuario usuario, Instant expiraEm) {}

  public LoginResult login(String login, String senha) {
    Usuario u = usuarios
      .findByEmailIgnoreCase(login.trim())
      .or(() -> usuarios.findByUnico(login.trim()))
      .orElse(null);
    boolean matches =
      senha.getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 72 &&
      encoder.matches(
        senha,
        u == null || u.getPassword() == null ? dummy : u.getPassword()
      );
    if (
      u == null || !matches || u.getStatus() != UsuarioStatus.ATIVO
    ) throw new ResponseStatusException(
      UNAUTHORIZED,
      "Usuário ou senha inválidos."
    );
    byte[] bytes = new byte[32];
    new SecureRandom().nextBytes(bytes);
    String token = Base64.getUrlEncoder()
      .withoutPadding()
      .encodeToString(bytes);
    Instant expires = Instant.now().plusSeconds(8 * 3600);
    mongo.insert(new Sessao(hash(token), u.getId(), expires));
    return new LoginResult(token, u, expires);
  }

  public Usuario authenticate(String token) {
    Sessao s = mongo.findById(hash(token), Sessao.class);
    if (s == null || !s.expiraEm().isAfter(Instant.now())) return null;
    return usuarios
      .findById(s.usuarioId())
      .filter(u -> u.getStatus() == UsuarioStatus.ATIVO)
      .orElse(null);
  }

  public void logout(String token) {
    mongo.remove(
      org.springframework.data.mongodb.core.query.Query.query(
        org.springframework.data.mongodb.core.query.Criteria.where("_id").is(
          hash(token)
        )
      ),
      Sessao.class
    );
  }

  private static String hash(String token) {
    try {
      return HexFormat.of().formatHex(
        MessageDigest.getInstance("SHA-256").digest(
          token.getBytes(java.nio.charset.StandardCharsets.UTF_8)
        )
      );
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }
}
