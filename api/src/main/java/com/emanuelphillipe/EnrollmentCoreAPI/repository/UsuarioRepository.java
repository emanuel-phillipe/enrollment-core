package com.emanuelphillipe.EnrollmentCoreAPI.repository;

import com.emanuelphillipe.EnrollmentCoreAPI.model.Usuario;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface UsuarioRepository extends MongoRepository<Usuario, String> {
}
