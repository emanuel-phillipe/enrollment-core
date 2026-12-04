package com.emanuelphillipe.EnrollmentCoreAPI.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("periodos")
public record Periodo(
  @Id String id,
  String nome,
  java.time.Instant inicio,
  java.time.Instant fim,
  Status status,
  long revisao
) {
  public enum Status {
    PLANEJADO,
    ABERTO,
    ENCERRADO,
  }
}
