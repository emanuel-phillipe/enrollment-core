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
}
