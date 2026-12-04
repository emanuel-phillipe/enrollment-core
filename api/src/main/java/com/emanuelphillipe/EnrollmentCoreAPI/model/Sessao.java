package com.emanuelphillipe.EnrollmentCoreAPI.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("sessoes")
public record Sessao(
  @Id String id,
  String usuarioId,
  @org.springframework.data.mongodb.core.index.Indexed(expireAfter = "0s")
  java.time.Instant expiraEm
) {}
