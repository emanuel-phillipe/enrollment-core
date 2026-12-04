package com.emanuelphillipe.EnrollmentCoreAPI.configuration;

import com.emanuelphillipe.EnrollmentCoreAPI.dto.Requests;
import com.emanuelphillipe.EnrollmentCoreAPI.model.*;
import com.emanuelphillipe.EnrollmentCoreAPI.service.*;
import java.time.Instant;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.stereotype.Component;

@Component
public class Bootstrap implements ApplicationRunner {

  private final MongoTemplate mongo;
  private final CatalogoService catalogo;
  private final MatriculaService matriculas;
  private final String password, email;
  private final boolean demo;

  public Bootstrap(
    MongoTemplate mongo,
    CatalogoService catalogo,
    MatriculaService matriculas,
    @Value("${app.bootstrap-password:}") String password,
    @Value("${app.bootstrap-email:secretaria@universidade.local}") String email,
    @Value("${app.seed-demo:false}") boolean demo
  ) {
    this.mongo = mongo;
    this.catalogo = catalogo;
    this.matriculas = matriculas;
    this.password = password;
    this.email = email;
    this.demo = demo;
  }

  @Override
  public void run(ApplicationArguments args) {
    for (Class<?> type : List.of(
      Usuario.class,
      Aluno.class,
      Curso.class,
      Disciplina.class,
      Periodo.class,
      Oferta.class,
      Matricula.class,
      Sessao.class,
      EventoCobranca.class
    ))
      if (!mongo.collectionExists(type)) mongo.createCollection(type);
    mongo
      .indexOps(Usuario.class)
      .ensureIndex(
        new Index()
          .named("uk_usuario_email")
          .on("email", Direction.ASC)
          .unique()
      );
    mongo
      .indexOps(Usuario.class)
      .ensureIndex(
        new Index().named("uk_usuario_cpf").on("cpf", Direction.ASC).unique()
      );
    mongo
      .indexOps(Usuario.class)
      .ensureIndex(
        new Index()
          .named("uk_usuario_unico")
          .on("unico", Direction.ASC)
          .unique()
      );
    mongo
      .indexOps(Aluno.class)
      .ensureIndex(new Index().on("usuarioId", Direction.ASC).unique());
    mongo
      .indexOps(Matricula.class)
      .ensureIndex(
        new Index()
          .on("alunoId", Direction.ASC)
          .on("periodoId", Direction.ASC)
          .unique()
      );
    mongo
      .indexOps(Oferta.class)
      .ensureIndex(
        new Index()
          .on("periodoId", Direction.ASC)
          .on("cursoId", Direction.ASC)
          .on("disciplinaId", Direction.ASC)
          .unique()
      );
    mongo
      .indexOps(Sessao.class)
      .ensureIndex(
        new Index()
          .on("expiraEm", Direction.ASC)
          .expire(java.time.Duration.ZERO)
      );
    mongo
      .indexOps(EventoCobranca.class)
      .ensureIndex(
        new Index()
          .on("status", Direction.ASC)
          .on("proximaTentativa", Direction.ASC)
      );
    if (
      mongo.count(
        new org.springframework.data.mongodb.core.query.Query(),
        Usuario.class
      ) > 0
    ) return;
    if (password.length() < 8) throw new IllegalStateException(
      "Banco vazio: configure APP_BOOTSTRAP_PASSWORD com pelo menos 8 caracteres."
    );
    catalogo.pessoa(
      new Requests.Pessoa(
        "Secretaria",
        "Acadêmica",
        email,
        "00000000001",
        "",
        password,
        TipoUsuario.ADMINISTRATIVO,
        null
      )
    );
    if (demo) seed();
  }

  private void seed() {
    Curso curso = catalogo.curso(
      null,
      new Requests.CursoInput("Engenharia de Software", 240, Turno.NOITE)
    );
    Usuario professor = catalogo.pessoa(
      new Requests.Pessoa(
        "Marina",
        "Costa",
        "professor@universidade.local",
        "00000000002",
        "",
        password,
        TipoUsuario.PROFESSOR,
        null
      )
    );
    List<Usuario> alunos = new ArrayList<>();
    String[] nomes = { "Emanuel", "Ana", "Lucas" };
    for (int i = 0; i < 3; i++) alunos.add(
      catalogo.pessoa(
        new Requests.Pessoa(
          nomes[i],
          "Silva",
          i == 0
            ? "aluno@universidade.local"
            : "aluno" + i + "@universidade.local",
          "0000000000" + (i + 3),
          "",
          password,
          TipoUsuario.ALUNO,
          curso.getId()
        )
      )
    );
    Periodo p = catalogo.periodo(
      new Requests.PeriodoInput(
        "2027.1",
        Instant.now().minusSeconds(3600),
        Instant.now().plusSeconds(30 * 86400)
      )
    );
    List<String> ids = new ArrayList<>();
    for (String nome : List.of(
      "Desenvolvimento Web",
      "Banco de Dados",
      "Engenharia de Requisitos",
      "Arquitetura de Software",
      "Qualidade de Software",
      "Interação Humano-Computador",
      "Sistemas Distribuídos"
    )) {
      Disciplina d = catalogo.disciplina(
        null,
        new Requests.DisciplinaInput(nome)
      );
      ids.add(
        catalogo
          .oferta(
            p.id(),
            new Requests.OfertaInput(
              curso.getId(),
              d.getId(),
              professor.getId(),
              4
            )
          )
          .id()
      );
    }
    matriculas.abrir(p.id());
    for (Usuario a : alunos)
      matriculas.salvar(
        a,
        p.id(),
        new Requests.Escolhas(ids.subList(0, 3), List.of())
      );
  }
}
