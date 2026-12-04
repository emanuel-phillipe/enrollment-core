package com.emanuelphillipe.EnrollmentCoreAPI.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("eventos_cobranca")
public record EventoCobranca(
  @Id String id,
  String matriculaId,
  String alunoId,
  String periodoId,
  long revisao,
  java.util.List<String> ofertas,
  java.time.Instant criadoEm,
  Status status,
  int tentativas,
  java.time.Instant proximaTentativa,
  String erro
) {
  public enum Status {
    PENDENTE,
    ENVIADO,
  }
}
