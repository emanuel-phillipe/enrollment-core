package com.emanuelphillipe.EnrollmentCoreAPI.repository;

import com.emanuelphillipe.EnrollmentCoreAPI.model.Usuario;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface UsuarioRepository extends MongoRepository<Usuario, String> {
  boolean existsByUnico(String unico);
  boolean existsByEmail(String email);
  boolean existsByCpf(String cpf);
  Optional<Usuario> findByEmailIgnoreCase(String email);
  Optional<Usuario> findByUnico(String unico);
}
