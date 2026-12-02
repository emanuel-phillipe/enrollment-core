package com.emanuelphillipe.EnrollmentCoreAPI.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

@Document(collection = "cursos")
public class Curso {

    @Id
    private String id;

    private String nome;
    private Integer creditos;
    private Turno turno;

    private List<String> idDisciplinas;
}
