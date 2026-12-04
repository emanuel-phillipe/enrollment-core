package com.emanuelphillipe.EnrollmentCoreAPI.service;

import static org.springframework.data.mongodb.core.query.Criteria.where;
import static org.springframework.data.mongodb.core.query.Query.query;

import com.emanuelphillipe.EnrollmentCoreAPI.model.*;
import java.net.URI;
import java.net.http.*;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.*;
import org.springframework.data.mongodb.core.query.*;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(
  name = "app.jobs-enabled",
  havingValue = "true",
  matchIfMissing = true
)
public class RotinasService {

  private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(
    RotinasService.class
  );
  private final MongoTemplate mongo;
  private final MatriculaService matriculas;
  private final ObjectMapper json;
  private final String url, secret;
  private final HttpClient http = HttpClient.newBuilder()
    .connectTimeout(Duration.ofSeconds(3))
    .build();

  public RotinasService(
    MongoTemplate mongo,
    MatriculaService matriculas,
    ObjectMapper json,
    @Value("${app.billing-url:}") String url,
    @Value("${app.billing-secret:}") String secret
  ) {
    this.mongo = mongo;
    this.matriculas = matriculas;
    this.json = json;
    this.url = url;
    this.secret = secret;
  }

  @Scheduled(fixedDelayString = "${app.jobs-delay:10000}", initialDelay = 15000)
  public void encerrarExpirados() {
    for (Periodo p : mongo.find(
      query(
        where("status").is(Periodo.Status.ABERTO).and("fim").lte(Instant.now())
      ),
      Periodo.class
    )) {
      try {
        matriculas.encerrar(p.id());
      } catch (RuntimeException e) {
        log.warn(
          "Não foi possível encerrar período {}; nova tentativa no próximo ciclo.",
          p.id()
        );
      }
    }
  }

  @Scheduled(fixedDelayString = "${app.jobs-delay:10000}", initialDelay = 15000)
  public void enviarCobrancas() {
    if (url.isBlank()) return; // Keep durable pending events until an endpoint is configured.
    for (int n = 0; n < 50; n++) {
      Instant now = Instant.now();
      EventoCobranca e = mongo.findAndModify(
        query(
          where("status")
            .is(EventoCobranca.Status.PENDENTE)
            .and("proximaTentativa")
            .lte(now)
        ).with(Sort.by("criadoEm", "revisao")),
        new Update()
          .inc("tentativas", 1)
          .set("proximaTentativa", now.plusSeconds(60)),
        FindAndModifyOptions.options().returnNew(true),
        EventoCobranca.class
      );
      if (e == null) return;
      try {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(url))
          .timeout(Duration.ofSeconds(5))
          .header("Content-Type", "application/json")
          .header("Idempotency-Key", e.id())
          .POST(
            HttpRequest.BodyPublishers.ofString(
              json.writeValueAsString(
                Map.of(
                  "eventoId",
                  e.id(),
                  "matriculaId",
                  e.matriculaId(),
                  "alunoId",
                  e.alunoId(),
                  "periodoId",
                  e.periodoId(),
                  "revisao",
                  e.revisao(),
                  "ofertas",
                  e.ofertas()
                )
              )
            )
          );
        if (!secret.isBlank()) request.header(
          "Authorization",
          "Bearer " + secret
        );
        int status = http
          .send(request.build(), HttpResponse.BodyHandlers.discarding())
          .statusCode();
        if (status < 200 || status >= 300) throw new IllegalStateException(
          "HTTP " + status
        );
        mongo.updateFirst(
          query(where("_id").is(e.id())),
          new Update()
            .set("status", EventoCobranca.Status.ENVIADO)
            .unset("erro"),
          EventoCobranca.class
        );
      } catch (Exception failure) {
        if (
          failure instanceof InterruptedException
        ) Thread.currentThread().interrupt();
        mongo.updateFirst(
          query(where("_id").is(e.id())),
          new Update()
            .set("erro", "Falha de entrega; aguardando nova tentativa.")
            .set(
              "proximaTentativa",
              Instant.now().plusSeconds(Math.min(3600, 30L * e.tentativas()))
            ),
          EventoCobranca.class
        );
        log.warn(
          "Cobrança {} pendente após tentativa {}.",
          e.id(),
          e.tentativas()
        );
      }
    }
  }
}
