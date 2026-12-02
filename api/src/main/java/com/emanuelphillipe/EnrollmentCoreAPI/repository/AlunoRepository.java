package com.emanuelphillipe.EnrollmentCoreAPI.repository;

import com.emanuelphillipe.EnrollmentCoreAPI.model.Aluno;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface AlunoRepository extends MongoRepository<Aluno, String> {
}
