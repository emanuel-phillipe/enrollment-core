package com.emanuelphillipe.EnrollmentCoreAPI.dto;

import com.emanuelphillipe.EnrollmentCoreAPI.model.AlunoStatus;
import com.emanuelphillipe.EnrollmentCoreAPI.model.TipoUsuario;
import com.emanuelphillipe.EnrollmentCoreAPI.model.UsuarioStatus;

public record AlunoResponse(
        String id,
        String alunoId,
        String cursoId,
        String unico,
        String nome,
        String sobrenome,
        String email,
        String telefone,
        String senha,
        String cpf,
        TipoUsuario tipo,
        UsuarioStatus statusUsuario,
        AlunoStatus statusAluno
) {
}