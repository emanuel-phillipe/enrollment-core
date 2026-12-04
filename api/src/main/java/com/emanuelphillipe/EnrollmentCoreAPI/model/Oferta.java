package com.emanuelphillipe.EnrollmentCoreAPI.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("ofertas")
public record Oferta(
  @Id String id,
  String periodoId,
  String cursoId,
  String disciplinaId,
  String professorId,
  int creditos,
  Status status
) {
  public enum Status {
    INSCRICOES_ABERTAS,
    ATIVA,
    CANCELADA,
  }
}
