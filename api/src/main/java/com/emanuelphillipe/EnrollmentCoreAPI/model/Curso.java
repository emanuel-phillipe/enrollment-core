package com.emanuelphillipe.EnrollmentCoreAPI.model;

import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "cursos")
public class Curso {

  @Id
  private String id;

  private String nome;
  private Integer creditos;
  private Turno turno;

  private List<String> idDisciplinas;

  public String getId() {
    return id;
  }

  public void setId(String value) {
    this.id = value;
  }

  public String getNome() {
    return nome;
  }

  public void setNome(String value) {
    this.nome = value;
  }

  public Integer getCreditos() {
    return creditos;
  }

  public void setCreditos(Integer value) {
    this.creditos = value;
  }

  public Turno getTurno() {
    return turno;
  }

  public void setTurno(Turno value) {
    this.turno = value;
  }

  public List<String> getIdDisciplinas() {
    return idDisciplinas;
  }

  public void setIdDisciplinas(List<String> value) {
    this.idDisciplinas = value;
  }
}
