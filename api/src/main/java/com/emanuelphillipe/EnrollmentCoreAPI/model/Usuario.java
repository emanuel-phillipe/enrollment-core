package com.emanuelphillipe.EnrollmentCoreAPI.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "usuarios")
public abstract class Usuario {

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
}
