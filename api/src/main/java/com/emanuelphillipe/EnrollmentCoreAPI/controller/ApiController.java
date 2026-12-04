package com.emanuelphillipe.EnrollmentCoreAPI.controller;

import static org.springframework.data.mongodb.core.query.Criteria.where;
import static org.springframework.data.mongodb.core.query.Query.query;

import com.emanuelphillipe.EnrollmentCoreAPI.dto.Requests;
import com.emanuelphillipe.EnrollmentCoreAPI.model.*;
import com.emanuelphillipe.EnrollmentCoreAPI.service.*;
import jakarta.validation.Valid;
import java.util.*;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class ApiController {

  private final AuthService auth;
  private final MongoTemplate mongo;
  private final CatalogoService catalogo;
  private final MatriculaService matriculas;

  public ApiController(
    AuthService auth,
    MongoTemplate mongo,
    CatalogoService catalogo,
    MatriculaService matriculas
  ) {
    this.auth = auth;
    this.mongo = mongo;
    this.catalogo = catalogo;
    this.matriculas = matriculas;
  }

  @PostMapping("/auth/login")
  public AuthService.LoginResult login(@RequestBody @Valid Requests.Login r) {
    return auth.login(r.login(), r.senha());
  }

  @GetMapping("/auth/me")
  public Usuario me(@AuthenticationPrincipal Usuario u) {
    return u;
  }

  @PostMapping("/auth/logout")
  public void logout(@RequestHeader("Authorization") String h) {
    auth.logout(h.substring(7));
  }

  public record OfertaView(
    Oferta oferta,
    String disciplina,
    String curso,
    String professor,
    long inscritos
  ) {}

  public record Painel(
    Usuario usuario,
    List<Curso> cursos,
    List<Disciplina> disciplinas,
    List<Periodo> periodos,
    List<OfertaView> ofertas,
    List<Usuario> pessoas,
    List<Aluno> alunos,
    List<Matricula> matriculas,
    List<EventoCobranca> cobrancas
  ) {}

  @GetMapping("/painel")
  public Painel painel(@AuthenticationPrincipal Usuario u) {
    boolean admin = u.getTipo() == TipoUsuario.ADMINISTRATIVO;
    List<Oferta> ofertas = mongo.findAll(Oferta.class);
    List<Matricula> ms = List.of();
    List<Aluno> as = List.of();
    if (u.getTipo() == TipoUsuario.ALUNO) {
      Aluno a = matriculas.aluno(u);
      as = List.of(a);
      ofertas = ofertas
        .stream()
        .filter(o -> o.cursoId().equals(a.getCursoId()))
        .toList();
      ms = mongo.find(query(where("alunoId").is(a.getId())), Matricula.class);
    } else if (u.getTipo() == TipoUsuario.PROFESSOR) ofertas = ofertas
      .stream()
      .filter(o -> o.professorId().equals(u.getId()))
      .toList();
    if (admin) {
      ms = mongo.findAll(Matricula.class);
      as = mongo.findAll(Aluno.class);
    }
    List<OfertaView> views = ofertas
      .stream()
      .map(o -> {
        Disciplina d = matriculas.require(o.disciplinaId(), Disciplina.class);
        Curso c = matriculas.require(o.cursoId(), Curso.class);
        Usuario p = matriculas.require(o.professorId(), Usuario.class);
        return new OfertaView(
          o,
          d.getNome(),
          c.getNome(),
          p.getNome() + " " + p.getSobrenome(),
          matriculas.inscritos(o.id())
        );
      })
      .toList();
    List<EventoCobranca> eventos = admin
      ? mongo.findAll(EventoCobranca.class)
      : u.getTipo() == TipoUsuario.ALUNO
        ? mongo.find(
            query(where("alunoId").is(as.getFirst().getId())),
            EventoCobranca.class
          )
        : List.of();
    return new Painel(
      u,
      mongo.findAll(Curso.class),
      mongo.findAll(Disciplina.class),
      mongo.findAll(Periodo.class),
      views,
      admin ? mongo.findAll(Usuario.class) : List.of(),
      as,
      ms,
      eventos
    );
  }

  public record Inscrito(String matricula, String nome, String email) {}

  @GetMapping("/professor/ofertas/{id}/alunos")
  public List<Inscrito> turma(
    @AuthenticationPrincipal Usuario u,
    @PathVariable String id
  ) {
    Oferta o = matriculas.require(id, Oferta.class);
    if (!o.professorId().equals(u.getId())) throw new ResponseStatusException(
      org.springframework.http.HttpStatus.FORBIDDEN,
      "Esta turma pertence a outro professor."
    );
    return mongo
      .find(query(where("obrigatorias").is(id)), Matricula.class)
      .stream()
      .map(m -> {
        Aluno a = matriculas.require(m.alunoId(), Aluno.class);
        Usuario p = matriculas.require(a.getUsuarioId(), Usuario.class);
        return new Inscrito(
          p.getUnico(),
          p.getNome() + " " + p.getSobrenome(),
          p.getEmail()
        );
      })
      .toList();
  }

  @PutMapping("/aluno/periodos/{id}/matricula")
  public Matricula salvar(
    @AuthenticationPrincipal Usuario u,
    @PathVariable String id,
    @RequestBody @Valid Requests.Escolhas r
  ) {
    return matriculas.salvar(u, id, r);
  }

  @DeleteMapping("/aluno/periodos/{id}/matricula")
  public Matricula cancelar(
    @AuthenticationPrincipal Usuario u,
    @PathVariable String id
  ) {
    return matriculas.salvar(
      u,
      id,
      new Requests.Escolhas(List.of(), List.of())
    );
  }

  @PostMapping("/admin/usuarios")
  public Usuario pessoa(@RequestBody @Valid Requests.Pessoa r) {
    return catalogo.pessoa(r);
  }

  @PutMapping("/admin/usuarios/{id}")
  public Usuario editarPessoa(
    @PathVariable String id,
    @RequestBody @Valid Requests.Pessoa r
  ) {
    return catalogo.editarPessoa(id, r);
  }

  @PostMapping("/admin/usuarios/{id}/status")
  public Usuario status(
    @PathVariable String id,
    @AuthenticationPrincipal Usuario u
  ) {
    return catalogo.statusPessoa(id, u);
  }

  @PostMapping("/admin/cursos")
  public Curso curso(@RequestBody @Valid Requests.CursoInput r) {
    return catalogo.curso(null, r);
  }

  @PutMapping("/admin/cursos/{id}")
  public Curso curso(
    @PathVariable String id,
    @RequestBody @Valid Requests.CursoInput r
  ) {
    return catalogo.curso(id, r);
  }

  @PostMapping("/admin/disciplinas")
  public Disciplina disciplina(@RequestBody @Valid Requests.DisciplinaInput r) {
    return catalogo.disciplina(null, r);
  }

  @PutMapping("/admin/disciplinas/{id}")
  public Disciplina disciplina(
    @PathVariable String id,
    @RequestBody @Valid Requests.DisciplinaInput r
  ) {
    return catalogo.disciplina(id, r);
  }

  @PostMapping("/admin/periodos")
  public Periodo periodo(@RequestBody @Valid Requests.PeriodoInput r) {
    return catalogo.periodo(r);
  }

  @PostMapping("/admin/periodos/{id}/ofertas")
  public Oferta oferta(
    @PathVariable String id,
    @RequestBody @Valid Requests.OfertaInput r
  ) {
    return catalogo.oferta(id, r);
  }

  @DeleteMapping("/admin/ofertas/{id}")
  public void removerOferta(@PathVariable String id) {
    catalogo.removerOferta(id);
  }

  @PostMapping("/admin/periodos/{id}/abrir")
  public Periodo abrir(@PathVariable String id) {
    return matriculas.abrir(id);
  }

  @PostMapping("/admin/periodos/{id}/encerrar")
  public Periodo encerrar(@PathVariable String id) {
    return matriculas.encerrar(id);
  }
}
