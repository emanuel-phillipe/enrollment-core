package com.emanuelphillipe.EnrollmentCoreAPI;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.emanuelphillipe.EnrollmentCoreAPI.dto.Requests;
import com.emanuelphillipe.EnrollmentCoreAPI.model.*;
import com.emanuelphillipe.EnrollmentCoreAPI.service.*;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.*;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

@EnabledIfEnvironmentVariable(named = "MONGODB_TEST_URI", matches = ".+")
@SpringBootTest(
  properties = {
    "app.bootstrap-password=TesteSeguro123!",
    "app.seed-demo=false",
    "app.jobs-enabled=false",
  }
)
@AutoConfigureMockMvc
class ApiIntegrationTest {

  @DynamicPropertySource
  static void properties(DynamicPropertyRegistry r) {
    String uri = System.getenv("MONGODB_TEST_URI");
    var cs = new com.mongodb.ConnectionString(uri);
    if (
      cs.getDatabase() == null || !cs.getDatabase().endsWith("_test")
    ) throw new IllegalArgumentException(
      "Use um banco isolado com sufixo _test."
    );
    r.add("spring.mongodb.uri", () -> uri);
  }

  @Autowired
  MockMvc mvc;

  @Autowired
  ObjectMapper json;

  @Autowired
  MongoTemplate mongo;

  @Autowired
  CatalogoService catalogo;

  @Autowired
  MatriculaService matriculas;

  @Autowired
  AuthService auth;

  Usuario admin, professor, aluno;
  Curso curso;
  Periodo periodo;
  List<String> ofertas;
  String password = "TesteSeguro123!";
  int cpf = 100;

  @BeforeEach
  void setup() {
    for (String name : mongo.getCollectionNames())
      mongo.getCollection(name).deleteMany(new org.bson.Document());
    admin = pessoa("admin", TipoUsuario.ADMINISTRATIVO, null);
    professor = pessoa("prof", TipoUsuario.PROFESSOR, null);
    curso = catalogo.curso(
      null,
      new Requests.CursoInput("Software", 240, Turno.NOITE)
    );
    aluno = pessoa("aluno", TipoUsuario.ALUNO, curso.getId());
    periodo = catalogo.periodo(
      new Requests.PeriodoInput(
        "2027.1",
        Instant.now().minusSeconds(300),
        Instant.now().plusSeconds(86400)
      )
    );
    ofertas = new ArrayList<>();
    for (int i = 0; i < 7; i++) {
      Disciplina d = catalogo.disciplina(
        null,
        new Requests.DisciplinaInput("Disciplina " + i)
      );
      ofertas.add(
        catalogo
          .oferta(
            periodo.id(),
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
    matriculas.abrir(periodo.id());
  }

  Usuario pessoa(String nome, TipoUsuario tipo, String cursoId) {
    return catalogo.pessoa(
      new Requests.Pessoa(
        nome,
        "Teste",
        nome + "@teste.local",
        String.format("%011d", cpf++),
        "",
        password,
        tipo,
        cursoId
      )
    );
  }

  String token(Usuario u) {
    return "Bearer " + auth.login(u.getEmail(), password).token();
  }

  @Test
  void autenticaSemExporSenhaERevogaSessao() throws Exception {
    mvc
      .perform(
        post("/api/auth/login")
          .contentType("application/json")
          .content(
            json.writeValueAsString(
              new Requests.Login(aluno.getEmail(), "errada")
            )
          )
      )
      .andExpect(status().isUnauthorized());
    mvc
      .perform(
        post("/api/auth/login")
          .contentType("application/json")
          .content(
            json.writeValueAsString(
              new Requests.Login(aluno.getEmail(), password)
            )
          )
      )
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.usuario.password").doesNotExist())
      .andExpect(jsonPath("$.token").isString());
    String t = token(aluno);
    mvc
      .perform(get("/api/auth/me").header("Authorization", t))
      .andExpect(status().isOk());
    mvc
      .perform(post("/api/auth/logout").header("Authorization", t))
      .andExpect(status().isOk());
    mvc
      .perform(get("/api/auth/me").header("Authorization", t))
      .andExpect(status().isUnauthorized());
    assertNotEquals(
      password,
      mongo.findById(aluno.getId(), Usuario.class).getPassword()
    );
    String expirado = token(aluno);
    mongo.updateMulti(
      new Query(),
      new Update().set("expiraEm", Instant.now().minusSeconds(1)),
      Sessao.class
    );
    mvc
      .perform(get("/api/auth/me").header("Authorization", expirado))
      .andExpect(status().isUnauthorized());
  }

  @Test
  void bloqueiaPerfisEOutrosProfessores() throws Exception {
    mvc.perform(get("/api/painel")).andExpect(status().isUnauthorized());
    mvc
      .perform(
        post("/api/admin/cursos")
          .header("Authorization", token(aluno))
          .contentType("application/json")
          .content("{}")
      )
      .andExpect(status().isForbidden());
    Usuario outro = pessoa("outroprof", TipoUsuario.PROFESSOR, null);
    mvc
      .perform(
        get("/api/professor/ofertas/" + ofertas.getFirst() + "/alunos").header(
          "Authorization",
          token(outro)
        )
      )
      .andExpect(status().isForbidden());
    mvc
      .perform(get("/api/painel").header("Authorization", token(aluno)))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.pessoas").isEmpty());
  }

  @Test
  void validaMatriculaCancelaENotificaNaMesmaTransacao() throws Exception {
    String t = token(aluno);
    String path = "/api/aluno/periodos/" + periodo.id() + "/matricula";
    mvc
      .perform(
        put(path)
          .header("Authorization", t)
          .contentType("application/json")
          .content(
            json.writeValueAsString(
              new Requests.Escolhas(
                ofertas.subList(0, 4),
                ofertas.subList(4, 6)
              )
            )
          )
      )
      .andExpect(status().isOk());
    assertEquals(1, matriculas.inscritos(ofertas.getFirst()));
    assertEquals(0, matriculas.inscritos(ofertas.get(4)));
    mvc
      .perform(
        put(path)
          .header("Authorization", t)
          .contentType("application/json")
          .content(
            json.writeValueAsString(
              new Requests.Escolhas(ofertas.subList(0, 5), List.of())
            )
          )
      )
      .andExpect(status().isBadRequest());
    mvc
      .perform(
        put(path)
          .header("Authorization", t)
          .contentType("application/json")
          .content(
            json.writeValueAsString(
              new Requests.Escolhas(
                List.of(ofertas.get(0)),
                List.of(ofertas.get(0))
              )
            )
          )
      )
      .andExpect(status().isBadRequest());
    assertEquals(1, mongo.findAll(EventoCobranca.class).size());
    mvc
      .perform(delete(path).header("Authorization", t))
      .andExpect(status().isOk());
    assertEquals(0, matriculas.inscritos(ofertas.getFirst()));
    assertTrue(
      mongo
        .findAll(EventoCobranca.class)
        .stream()
        .anyMatch(e -> e.ofertas().isEmpty())
    );
  }

  @Test
  void encerraComLimiarTresEAtualizaCobranca() throws Exception {
    Usuario b = pessoa("b", TipoUsuario.ALUNO, curso.getId()),
      c = pessoa("c", TipoUsuario.ALUNO, curso.getId());
    matriculas.salvar(
      aluno,
      periodo.id(),
      new Requests.Escolhas(List.of(ofertas.get(0), ofertas.get(1)), List.of())
    );
    for (Usuario u : List.of(b, c))
      matriculas.salvar(
        u,
        periodo.id(),
        new Requests.Escolhas(List.of(ofertas.get(0)), List.of())
      );
    matriculas.encerrar(periodo.id());
    assertEquals(
      Oferta.Status.ATIVA,
      mongo.findById(ofertas.get(0), Oferta.class).status()
    );
    assertEquals(
      Oferta.Status.CANCELADA,
      mongo.findById(ofertas.get(1), Oferta.class).status()
    );
    assertTrue(
      matriculas
        .doPeriodo(periodo.id())
        .stream()
        .allMatch(m -> m.obrigatorias().equals(List.of(ofertas.get(0))))
    );
    assertThrows(
      org.springframework.web.server.ResponseStatusException.class,
      () ->
        matriculas.salvar(
          aluno,
          periodo.id(),
          new Requests.Escolhas(List.of(), List.of())
        )
    );
    long events = mongo.findAll(EventoCobranca.class).size();
    matriculas.encerrar(periodo.id());
    assertEquals(events, mongo.findAll(EventoCobranca.class).size());
    mvc
      .perform(
        get("/api/professor/ofertas/" + ofertas.get(0) + "/alunos").header(
          "Authorization",
          token(professor)
        )
      )
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.length()").value(3));
  }

  @Test
  void impedeVaga61MesmoComConcorrencia() throws Exception {
    String oferta = ofertas.getFirst();
    for (int i = 0; i < 59; i++) mongo.insert(
      new Matricula(
        UUID.randomUUID().toString(),
        "fixture-" + i,
        periodo.id(),
        List.of(oferta),
        List.of(),
        1,
        Instant.now()
      )
    );
    Usuario b = pessoa("concorrente", TipoUsuario.ALUNO, curso.getId());
    CountDownLatch start = new CountDownLatch(1);
    try (var executor = Executors.newFixedThreadPool(2)) {
      List<Future<Boolean>> results = new ArrayList<>();
      for (Usuario u : List.of(aluno, b))
        results.add(
          executor.submit(() -> {
            start.await();
            try {
              matriculas.salvar(
                u,
                periodo.id(),
                new Requests.Escolhas(List.of(oferta), List.of())
              );
              return true;
            } catch (RuntimeException e) {
              return false;
            }
          })
        );
      start.countDown();
      int success = 0;
      for (var result : results) if (result.get()) success++;
      assertEquals(1, success);
      assertEquals(60, matriculas.inscritos(oferta));
    }
    assertThrows(
      org.springframework.web.server.ResponseStatusException.class,
      () ->
        matriculas.salvar(
          pessoa("semvaga", TipoUsuario.ALUNO, curso.getId()),
          periodo.id(),
          new Requests.Escolhas(List.of(oferta), List.of())
        )
    );
  }

  @Test
  void impedeForaDoPrazoECursoDiferenteSemNotificar() {
    Curso outro = catalogo.curso(
      null,
      new Requests.CursoInput("Outro curso", 120, Turno.MANHA)
    );
    Usuario fora = pessoa("fora", TipoUsuario.ALUNO, outro.getId());
    assertThrows(
      org.springframework.web.server.ResponseStatusException.class,
      () ->
        matriculas.salvar(
          fora,
          periodo.id(),
          new Requests.Escolhas(List.of(ofertas.getFirst()), List.of())
        )
    );
    mongo.updateFirst(
      Query.query(Criteria.where("_id").is(periodo.id())),
      new Update().set("fim", Instant.now().minusSeconds(1)),
      Periodo.class
    );
    assertThrows(
      org.springframework.web.server.ResponseStatusException.class,
      () ->
        matriculas.salvar(
          aluno,
          periodo.id(),
          new Requests.Escolhas(List.of(ofertas.getFirst()), List.of())
        )
    );
    assertTrue(mongo.findAll(EventoCobranca.class).isEmpty());
  }

  @Test
  void rejeitaCadastrosInvalidosEUsuarioInativo() throws Exception {
    mvc
      .perform(
        post("/api/admin/cursos")
          .header("Authorization", token(admin))
          .contentType("application/json")
          .content("{\"nome\":\"\",\"creditos\":0,\"turno\":\"NOITE\"}")
      )
      .andExpect(status().isBadRequest());
    assertThrows(
      org.springframework.web.server.ResponseStatusException.class,
      () ->
        catalogo.pessoa(
          new Requests.Pessoa(
            "Duplicado",
            "Teste",
            aluno.getEmail(),
            "88888888888",
            "",
            password,
            TipoUsuario.PROFESSOR,
            null
          )
        )
    );
    String t = token(aluno);
    catalogo.statusPessoa(aluno.getId(), admin);
    mvc
      .perform(get("/api/painel").header("Authorization", t))
      .andExpect(status().isUnauthorized());
  }

  @Test
  void entregaCobrancaEReenviaAposFalha() throws Exception {
    matriculas.salvar(
      aluno,
      periodo.id(),
      new Requests.Escolhas(List.of(ofertas.getFirst()), List.of())
    );
    var server = com.sun.net.httpserver.HttpServer.create(
      new java.net.InetSocketAddress("127.0.0.1", 0),
      0
    );
    var status = new java.util.concurrent.atomic.AtomicInteger(503);
    var key = new java.util.concurrent.atomic.AtomicReference<String>();
    var payload = new java.util.concurrent.atomic.AtomicReference<String>();
    server.createContext("/cobrancas", exchange -> {
      key.set(exchange.getRequestHeaders().getFirst("Idempotency-Key"));
      payload.set(
        new String(
          exchange.getRequestBody().readAllBytes(),
          java.nio.charset.StandardCharsets.UTF_8
        )
      );
      exchange.sendResponseHeaders(status.get(), -1);
      exchange.close();
    });
    server.start();
    try {
      RotinasService rotinas = new RotinasService(
        mongo,
        matriculas,
        json,
        "http://127.0.0.1:" + server.getAddress().getPort() + "/cobrancas",
        ""
      );
      rotinas.enviarCobrancas();
      EventoCobranca evento = mongo.findAll(EventoCobranca.class).getFirst();
      assertEquals(EventoCobranca.Status.PENDENTE, evento.status());
      assertEquals(1, evento.tentativas());
      mongo.updateFirst(
        Query.query(Criteria.where("_id").is(evento.id())),
        new Update().set("proximaTentativa", Instant.now().minusSeconds(1)),
        EventoCobranca.class
      );
      status.set(204);
      rotinas.enviarCobrancas();
      evento = mongo.findById(evento.id(), EventoCobranca.class);
      assertEquals(EventoCobranca.Status.ENVIADO, evento.status());
      assertEquals(2, evento.tentativas());
      assertEquals(evento.id(), key.get());
      assertTrue(payload.get().contains(ofertas.getFirst()));
    } finally {
      server.stop(0);
    }
  }

  @Test
  void rotinaEncerraPeriodoExpirado() {
    mongo.updateFirst(
      Query.query(Criteria.where("_id").is(periodo.id())),
      new Update().set("fim", Instant.now().minusSeconds(1)),
      Periodo.class
    );
    new RotinasService(mongo, matriculas, json, "", "").encerrarExpirados();
    assertEquals(
      Periodo.Status.ENCERRADO,
      mongo.findById(periodo.id(), Periodo.class).status()
    );
  }
}
