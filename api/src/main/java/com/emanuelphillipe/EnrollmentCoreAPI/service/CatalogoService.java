package com.emanuelphillipe.EnrollmentCoreAPI.service;

import static org.springframework.data.mongodb.core.query.Criteria.where;
import static org.springframework.data.mongodb.core.query.Query.query;
import static org.springframework.http.HttpStatus.*;

import com.emanuelphillipe.EnrollmentCoreAPI.dto.*;
import com.emanuelphillipe.EnrollmentCoreAPI.model.*;
import java.util.*;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CatalogoService {

  private final MongoTemplate mongo;
  private final MatriculaService matriculas;
  private final AlunoService alunos;
  private final PasswordEncoder passwords;

  public CatalogoService(
    MongoTemplate mongo,
    MatriculaService matriculas,
    AlunoService alunos,
    PasswordEncoder passwords
  ) {
    this.mongo = mongo;
    this.matriculas = matriculas;
    this.alunos = alunos;
    this.passwords = passwords;
  }

  @Transactional
  public Usuario pessoa(Requests.Pessoa r) {
    if (r.tipo() == TipoUsuario.ALUNO) return matriculas.require(
      alunos
        .create(
          new CreateAlunoRequest(
            r.nome(),
            r.sobrenome(),
            r.email(),
            r.telefone(),
            r.senha(),
            r.cpf(),
            r.cursoId()
          )
        )
        .id(),
      Usuario.class
    );
    return alunos.createUsuario(r);
  }

  @Transactional
  public Usuario editarPessoa(String id, Requests.Pessoa r) {
    Usuario u = matriculas.require(id, Usuario.class);
    if (u.getTipo() != r.tipo()) throw new ResponseStatusException(
      BAD_REQUEST,
      "O perfil de um usuário não pode ser alterado."
    );
    if (
      mongo.exists(
        query(
          where("email")
            .is(r.email().trim().toLowerCase(java.util.Locale.ROOT))
            .and("_id")
            .ne(id)
        ),
        Usuario.class
      ) ||
      mongo.exists(
        query(where("cpf").is(r.cpf()).and("_id").ne(id)),
        Usuario.class
      )
    ) throw new ResponseStatusException(
      CONFLICT,
      "E-mail ou CPF já cadastrado."
    );
    if (r.tipo() == TipoUsuario.ALUNO) {
      Aluno a = matriculas.aluno(u);
      matriculas.require(r.cursoId(), Curso.class);
      if (
        !a.getCursoId().equals(r.cursoId()) &&
        mongo.exists(query(where("alunoId").is(a.getId())), Matricula.class)
      ) throw new ResponseStatusException(
        CONFLICT,
        "Aluno com histórico de matrícula não pode trocar de curso neste protótipo."
      );
      a.setCursoId(r.cursoId());
      mongo.save(a);
    }
    if (
      r.senha().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72
    ) throw new ResponseStatusException(
      BAD_REQUEST,
      "A senha excede 72 bytes."
    );
    u.setNome(r.nome().trim());
    u.setSobrenome(r.sobrenome().trim());
    u.setEmail(r.email().trim().toLowerCase(java.util.Locale.ROOT));
    u.setCpf(r.cpf());
    u.setTelefone(r.telefone());
    u.setPassword(passwords.encode(r.senha()));
    return mongo.save(u);
  }

  @Transactional
  public Usuario statusPessoa(String id, Usuario atual) {
    if (id.equals(atual.getId())) throw new ResponseStatusException(
      CONFLICT,
      "Você não pode inativar sua própria conta."
    );
    Usuario u = matriculas.require(id, Usuario.class);
    u.setStatus(
      u.getStatus() == UsuarioStatus.ATIVO
        ? UsuarioStatus.INATIVO
        : UsuarioStatus.ATIVO
    );
    return mongo.save(u);
  }

  @Transactional
  public Curso curso(String id, Requests.CursoInput r) {
    Curso c = id == null ? new Curso() : matriculas.require(id, Curso.class);
    if (id == null) {
      c.setId(UUID.randomUUID().toString());
      c.setIdDisciplinas(new ArrayList<>());
    }
    c.setNome(r.nome().trim());
    c.setCreditos(r.creditos());
    c.setTurno(r.turno());
    return mongo.save(c);
  }

  @Transactional
  public Disciplina disciplina(String id, Requests.DisciplinaInput r) {
    Disciplina d =
      id == null ? new Disciplina() : matriculas.require(id, Disciplina.class);
    if (id == null) {
      d.setId(UUID.randomUUID().toString());
    }
    d.setNome(r.nome().trim());
    return mongo.save(d);
  }

  @Transactional
  public Periodo periodo(Requests.PeriodoInput r) {
    if (
      !r.fim().isAfter(r.inicio()) || !r.fim().isAfter(java.time.Instant.now())
    ) throw new ResponseStatusException(
      BAD_REQUEST,
      "As datas do período são inválidas."
    );
    return mongo.insert(
      new Periodo(
        UUID.randomUUID().toString(),
        r.nome().trim(),
        r.inicio(),
        r.fim(),
        Periodo.Status.PLANEJADO,
        0
      )
    );
  }

  @Transactional
  public Oferta oferta(String periodoId, Requests.OfertaInput r) {
    Periodo p = matriculas.lock(periodoId);
    if (
      p.status() != Periodo.Status.PLANEJADO
    ) throw new ResponseStatusException(
      CONFLICT,
      "O currículo só pode ser alterado no planejamento."
    );
    Curso c = matriculas.require(r.cursoId(), Curso.class);
    matriculas.require(r.disciplinaId(), Disciplina.class);
    Usuario professor = matriculas.require(r.professorId(), Usuario.class);
    if (
      professor.getTipo() != TipoUsuario.PROFESSOR ||
      professor.getStatus() != UsuarioStatus.ATIVO
    ) throw new ResponseStatusException(
      BAD_REQUEST,
      "Selecione um professor ativo."
    );
    if (
      mongo.exists(
        query(
          where("periodoId")
            .is(periodoId)
            .and("cursoId")
            .is(c.getId())
            .and("disciplinaId")
            .is(r.disciplinaId())
        ),
        Oferta.class
      )
    ) throw new ResponseStatusException(
      CONFLICT,
      "Disciplina já oferecida neste currículo."
    );
    Set<String> ids = new LinkedHashSet<>(
      c.getIdDisciplinas() == null ? List.of() : c.getIdDisciplinas()
    );
    ids.add(r.disciplinaId());
    c.setIdDisciplinas(new ArrayList<>(ids));
    mongo.save(c);
    return mongo.insert(
      new Oferta(
        UUID.randomUUID().toString(),
        periodoId,
        r.cursoId(),
        r.disciplinaId(),
        r.professorId(),
        r.creditos(),
        Oferta.Status.INSCRICOES_ABERTAS
      )
    );
  }

  @Transactional
  public void removerOferta(String id) {
    Oferta o = matriculas.require(id, Oferta.class);
    Periodo p = matriculas.lock(o.periodoId());
    if (
      p.status() != Periodo.Status.PLANEJADO
    ) throw new ResponseStatusException(
      CONFLICT,
      "O currículo já foi publicado."
    );
    mongo.remove(o);
    Curso c = matriculas.require(o.cursoId(), Curso.class);
    if (
      !mongo.exists(
        query(
          where("cursoId")
            .is(c.getId())
            .and("disciplinaId")
            .is(o.disciplinaId())
        ),
        Oferta.class
      )
    ) {
      c.setIdDisciplinas(
        c
          .getIdDisciplinas()
          .stream()
          .filter(d -> !d.equals(o.disciplinaId()))
          .toList()
      );
      mongo.save(c);
    }
  }
}
