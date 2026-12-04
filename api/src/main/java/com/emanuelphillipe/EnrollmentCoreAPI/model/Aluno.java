package com.emanuelphillipe.EnrollmentCoreAPI.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "alunos")
public class Aluno {

  @Id
  private String id;

  private AlunoStatus status;

  private String usuarioId;
  private String cursoId;

  public AlunoStatus getStatus() {
    return status;
  }

  public void setStatus(AlunoStatus status) {
    this.status = status;
  }

  public String getUsuarioId() {
    return usuarioId;
  }

  public void setUsuarioId(String usuarioId) {
    this.usuarioId = usuarioId;
  }

  public String getCursoId() {
    return cursoId;
  }

  public void setCursoId(String cursoId) {
    this.cursoId = cursoId;
  }

  public String getId() {
    return id;
  }

  public void setId(String value) {
    this.id = value;
  }
}
