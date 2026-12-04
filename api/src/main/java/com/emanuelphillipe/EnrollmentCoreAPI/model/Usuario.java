package com.emanuelphillipe.EnrollmentCoreAPI.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "usuarios")
public class Usuario {

  @Id
  private String id;

  @Indexed(name = "uk_usuario_unico", unique = true)
  private String unico;

  @Indexed(name = "uk_usuario_cpf", unique = true)
  private String cpf;

  private TipoUsuario tipo;
  private String nome;
  private String sobrenome;
  private UsuarioStatus status;

  @Indexed(name = "uk_usuario_email", unique = true)
  private String email;

  private String password;

  private String telefone;

  public String getUnico() {
    return unico;
  }

  public void setUnico(String unico) {
    this.unico = unico;
  }

  public String getCpf() {
    return cpf;
  }

  public void setCpf(String cpf) {
    this.cpf = cpf;
  }

  public TipoUsuario getTipo() {
    return tipo;
  }

  public void setTipo(TipoUsuario tipo) {
    this.tipo = tipo;
  }

  public String getNome() {
    return nome;
  }

  public void setNome(String nome) {
    this.nome = nome;
  }

  public String getSobrenome() {
    return sobrenome;
  }

  public void setSobrenome(String sobrenome) {
    this.sobrenome = sobrenome;
  }

  public UsuarioStatus getStatus() {
    return status;
  }

  public void setStatus(UsuarioStatus status) {
    this.status = status;
  }

  public String getEmail() {
    return email;
  }

  public void setEmail(String email) {
    this.email = email;
  }

  @com.fasterxml.jackson.annotation.JsonIgnore
  public String getPassword() {
    return password;
  }

  public void setPassword(String password) {
    this.password = password;
  }

  public String getTelefone() {
    return telefone;
  }

  public void setTelefone(String telefone) {
    this.telefone = telefone;
  }

  public String getId() {
    return id;
  }

  public void setId(String value) {
    this.id = value;
  }
}
