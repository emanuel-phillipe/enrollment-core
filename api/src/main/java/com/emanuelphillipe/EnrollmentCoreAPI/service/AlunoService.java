package com.emanuelphillipe.EnrollmentCoreAPI.service;

import com.emanuelphillipe.EnrollmentCoreAPI.dto.AlunoResponse;
import com.emanuelphillipe.EnrollmentCoreAPI.dto.CreateAlunoRequest;
import com.emanuelphillipe.EnrollmentCoreAPI.repository.AlunoRepository;
import com.emanuelphillipe.EnrollmentCoreAPI.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AlunoService {

    private final AlunoRepository alunoRepository;
    private final UsuarioRepository usuarioRepository;

    public AlunoService(AlunoRepository alunoRepository, UsuarioRepository usuarioRepository) {
        this.alunoRepository = alunoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional
    public AlunoResponse create(CreateAlunoRequest createAlunoRequest){

    }
}
