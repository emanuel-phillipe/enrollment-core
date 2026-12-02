package com.emanuelphillipe.EnrollmentCoreAPI.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

@Document(collection = "disciplinas")
public class Disciplina {

    @Id
    private String id;

    private DisciplinasStatus status;
    private String nome;
    private List<String> idAlunos;
}
