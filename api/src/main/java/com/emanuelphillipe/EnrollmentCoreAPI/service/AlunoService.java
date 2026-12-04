package com.emanuelphillipe.EnrollmentCoreAPI.service;

import static org.springframework.http.HttpStatus.*;

import com.emanuelphillipe.EnrollmentCoreAPI.dto.*;
import com.emanuelphillipe.EnrollmentCoreAPI.model.*;
import com.emanuelphillipe.EnrollmentCoreAPI.repository.*;
import java.util.UUID;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AlunoService {

  private final AlunoRepository alunos;
  private final UsuarioRepository usuarios;
  private final PasswordEncoder passwords;
  private final MongoTemplate mongo;

  public AlunoService(
    AlunoRepository alunos,
    UsuarioRepository usuarios,
    PasswordEncoder passwords,
    MongoTemplate mongo
  ) {
    this.alunos = alunos;
    this.usuarios = usuarios;
    this.passwords = passwords;
    this.mongo = mongo;
  }

  @Transactional
  public AlunoResponse create(CreateAlunoRequest r) {
    Usuario u = createUsuario(
      new Requests.Pessoa(
        r.nome(),
        r.sobrenome(),
        r.email(),
        r.cpf(),
        r.telefone(),
        r.senha(),
        TipoUsuario.ALUNO,
        r.cursoId()
      )
    );
    Aluno a = new Aluno();
    a.setId(UUID.randomUUID().toString());
    a.setUsuarioId(u.getId());
    a.setCursoId(r.cursoId());
    a.setStatus(AlunoStatus.EM_PROCESSO_MATRICULA);
    alunos.save(a);
    return new AlunoResponse(
      u.getId(),
      a.getId(),
      a.getCursoId(),
      u.getUnico(),
      u.getNome(),
      u.getSobrenome(),
      u.getEmail(),
      u.getTelefone(),
      u.getCpf(),
      u.getTipo(),
      u.getStatus(),
      a.getStatus()
    );
  }

  public Usuario createUsuario(Requests.Pessoa r) {
    if (
      r.tipo() == TipoUsuario.ALUNO &&
      (r.cursoId() == null || mongo.findById(r.cursoId(), Curso.class) == null)
    ) throw new ResponseStatusException(
      BAD_REQUEST,
      "Selecione um curso válido."
    );
    String email = r.email().trim().toLowerCase(java.util.Locale.ROOT);
    if (
      usuarios.existsByEmail(email) || usuarios.existsByCpf(r.cpf())
    ) throw new ResponseStatusException(
      CONFLICT,
      "E-mail ou CPF já cadastrado."
    );
    if (
      r.senha().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72
    ) throw new ResponseStatusException(
      BAD_REQUEST,
      "A senha excede 72 bytes."
    );
    Usuario u = new Usuario();
    u.setId(UUID.randomUUID().toString());
    u.setUnico(createUnicoID(r.nome() + " " + r.sobrenome()));
    u.setNome(r.nome().trim());
    u.setSobrenome(r.sobrenome().trim());
    u.setCpf(r.cpf());
    u.setEmail(email);
    u.setTelefone(r.telefone());
    u.setTipo(r.tipo());
    u.setStatus(UsuarioStatus.ATIVO);
    u.setPassword(passwords.encode(r.senha()));
    return usuarios.save(u);
  }

  public String createUnicoID(String nomeCompleto) {
    if (
      nomeCompleto == null || nomeCompleto.isBlank()
    ) throw new IllegalArgumentException("O nome não pode ser vazio.");
    String[] partes = nomeCompleto.trim().split("\\s+");
    String id;
    do {
      id =
        (
          "" +
          partes[0].charAt(0) +
          partes[partes.length - 1].charAt(0)
        ).toUpperCase(java.util.Locale.ROOT) +
        "-" +
        UUID.randomUUID().toString().substring(0, 8);
    } while (usuarios.existsByUnico(id));
    return id;
  }
}
