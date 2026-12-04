package com.emanuelphillipe.EnrollmentCoreAPI.service;

import static org.springframework.data.mongodb.core.query.Criteria.where;
import static org.springframework.data.mongodb.core.query.Query.query;
import static org.springframework.http.HttpStatus.*;

import com.emanuelphillipe.EnrollmentCoreAPI.dto.Requests;
import com.emanuelphillipe.EnrollmentCoreAPI.model.*;
import java.time.Instant;
import java.util.*;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MatriculaService {

  private final MongoTemplate mongo;

  public MatriculaService(MongoTemplate mongo) {
    this.mongo = mongo;
  }

  public <T> T require(String id, Class<T> type) {
    T value = id == null ? null : mongo.findById(id, type);
    if (value == null) throw new ResponseStatusException(
      NOT_FOUND,
      "Registro não encontrado."
    );
    return value;
  }

  public Aluno aluno(Usuario u) {
    Aluno a = mongo.findOne(
      query(where("usuarioId").is(u.getId())),
      Aluno.class
    );
    if (a == null) throw new ResponseStatusException(
      NOT_FOUND,
      "Cadastro acadêmico não encontrado."
    );
    return a;
  }

  // Every write affecting enrollment acquires the same document inside the transaction.
  // A competing writer aborts with 409; counts can never commit above 60.
  public Periodo lock(String id) {
    Periodo p = require(id, Periodo.class);
    mongo.updateFirst(
      query(where("_id").is(id)),
      new Update().inc("revisao", 1),
      Periodo.class
    );
    return p;
  }

  public List<Matricula> doPeriodo(String id) {
    return mongo.find(query(where("periodoId").is(id)), Matricula.class);
  }

  public long inscritos(String ofertaId) {
    return mongo.count(
      query(where("obrigatorias").is(ofertaId)),
      Matricula.class
    );
  }

  @Transactional
  public Matricula salvar(
    Usuario usuario,
    String periodoId,
    Requests.Escolhas escolhas
  ) {
    Periodo p = lock(periodoId);
    Instant now = Instant.now();
    if (
      p.status() != Periodo.Status.ABERTO ||
      now.isBefore(p.inicio()) ||
      !now.isBefore(p.fim())
    ) throw new ResponseStatusException(
      CONFLICT,
      "O período de matrículas não está aberto."
    );
    Aluno a = aluno(usuario);
    Matricula old = mongo.findOne(
      query(where("alunoId").is(a.getId()).and("periodoId").is(periodoId)),
      Matricula.class
    );
    validarEscolhas(escolhas);
    if (
      old == null && escolhas.obrigatorias().isEmpty()
    ) throw new ResponseStatusException(
      CONFLICT,
      "Não há matrícula para cancelar. Selecione ao menos uma obrigatória."
    );
    List<String> all = new ArrayList<>(escolhas.obrigatorias());
    all.addAll(escolhas.alternativas());
    for (String id : all) {
      Oferta o = require(id, Oferta.class);
      if (
        !o.periodoId().equals(periodoId) ||
        !o.cursoId().equals(a.getCursoId()) ||
        o.status() != Oferta.Status.INSCRICOES_ABERTAS
      ) throw new ResponseStatusException(
        BAD_REQUEST,
        "Escolha uma oferta aberta do seu curso e período."
      );
      if (
        escolhas.obrigatorias().contains(id) &&
        (old == null || !old.obrigatorias().contains(id)) &&
        inscritos(id) >= 60
      ) throw new ResponseStatusException(
        CONFLICT,
        "Uma das disciplinas atingiu o limite de 60 alunos."
      );
    }
    if (
      old != null &&
      old.obrigatorias().equals(escolhas.obrigatorias()) &&
      old.alternativas().equals(escolhas.alternativas())
    ) return old;
    Matricula m = new Matricula(
      old == null ? UUID.randomUUID().toString() : old.id(),
      a.getId(),
      periodoId,
      List.copyOf(escolhas.obrigatorias()),
      List.copyOf(escolhas.alternativas()),
      old == null ? 1 : old.revisao() + 1,
      now
    );
    mongo.save(m);
    atualizarStatus(a);
    notificar(m);
    return m;
  }

  public static void validarEscolhas(Requests.Escolhas e) {
    if (
      e.obrigatorias() == null ||
      e.alternativas() == null ||
      e.obrigatorias().size() > 4 ||
      e.alternativas().size() > 2
    ) throw new ResponseStatusException(
      BAD_REQUEST,
      "Selecione até 4 obrigatórias e 2 alternativas."
    );
    List<String> all = new ArrayList<>(e.obrigatorias());
    all.addAll(e.alternativas());
    if (
      all.stream().anyMatch(v -> v == null || v.isBlank()) ||
      new HashSet<>(all).size() != all.size()
    ) throw new ResponseStatusException(
      BAD_REQUEST,
      "As escolhas devem ser distintas."
    );
    if (
      e.obrigatorias().isEmpty() && !e.alternativas().isEmpty()
    ) throw new ResponseStatusException(
      BAD_REQUEST,
      "Selecione ao menos uma obrigatória antes das alternativas."
    );
  }

  @Transactional
  public Periodo abrir(String id) {
    Periodo p = lock(id);
    if (
      p.status() != Periodo.Status.PLANEJADO || !p.fim().isAfter(Instant.now())
    ) throw new ResponseStatusException(
      CONFLICT,
      "O período não pode ser aberto."
    );
    if (
      mongo.count(query(where("periodoId").is(id)), Oferta.class) == 0
    ) throw new ResponseStatusException(
      CONFLICT,
      "Monte o currículo antes de abrir o período."
    );
    Periodo next = new Periodo(
      p.id(),
      p.nome(),
      p.inicio(),
      p.fim(),
      Periodo.Status.ABERTO,
      p.revisao() + 1
    );
    return mongo.save(next);
  }

  @Transactional
  public Periodo encerrar(String id) {
    Periodo p = lock(id);
    if (p.status() == Periodo.Status.ENCERRADO) return p;
    if (p.status() != Periodo.Status.ABERTO) throw new ResponseStatusException(
      CONFLICT,
      "Abra o período antes de encerrá-lo."
    );
    List<Oferta> ofertas = mongo.find(
      query(where("periodoId").is(id)),
      Oferta.class
    );
    Set<String> canceladas = new HashSet<>();
    for (Oferta o : ofertas) {
      boolean ativa = inscritos(o.id()) >= 3;
      if (!ativa) canceladas.add(o.id());
      mongo.save(
        new Oferta(
          o.id(),
          o.periodoId(),
          o.cursoId(),
          o.disciplinaId(),
          o.professorId(),
          o.creditos(),
          ativa ? Oferta.Status.ATIVA : Oferta.Status.CANCELADA
        )
      );
    }
    for (Matricula m : doPeriodo(id)) {
      List<String> validas = m
        .obrigatorias()
        .stream()
        .filter(o -> !canceladas.contains(o))
        .toList();
      List<String> alternativas = m
        .alternativas()
        .stream()
        .filter(o -> !canceladas.contains(o))
        .toList();
      if (
        !validas.equals(m.obrigatorias()) ||
        !alternativas.equals(m.alternativas())
      ) {
        Matricula next = new Matricula(
          m.id(),
          m.alunoId(),
          m.periodoId(),
          validas,
          alternativas,
          m.revisao() + 1,
          Instant.now()
        );
        mongo.save(next);
        notificar(next);
        atualizarStatus(require(m.alunoId(), Aluno.class));
      }
    }
    Periodo next = new Periodo(
      p.id(),
      p.nome(),
      p.inicio(),
      p.fim(),
      Periodo.Status.ENCERRADO,
      p.revisao() + 1
    );
    return mongo.save(next);
  }

  private void atualizarStatus(Aluno a) {
    boolean temDisciplinas = mongo.exists(
      query(where("alunoId").is(a.getId()).and("obrigatorias.0").exists(true)),
      Matricula.class
    );
    a.setStatus(
      temDisciplinas
        ? AlunoStatus.PENDENTE_PAGAMENTO
        : AlunoStatus.EM_PROCESSO_MATRICULA
    );
    mongo.save(a);
  }

  private void notificar(Matricula m) {
    mongo.insert(
      new EventoCobranca(
        UUID.randomUUID().toString(),
        m.id(),
        m.alunoId(),
        m.periodoId(),
        m.revisao(),
        m.obrigatorias(),
        Instant.now(),
        EventoCobranca.Status.PENDENTE,
        0,
        Instant.now(),
        null
      )
    );
  }
}
