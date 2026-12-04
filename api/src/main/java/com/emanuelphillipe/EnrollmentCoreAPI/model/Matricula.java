package com.emanuelphillipe.EnrollmentCoreAPI.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("matriculas")
public record Matricula(
  @Id String id,
  String alunoId,
  String periodoId,
  java.util.List<String> obrigatorias,
  java.util.List<String> alternativas,
  long revisao,
  java.time.Instant atualizadaEm
) {}
