package com.emanuelphillipe.EnrollmentCoreAPI.dto;

public record CreateAlunoRequest(
        String nome,
        String sobrenome,
        String email,
        String telefone,
        String senha,
        String cpf
) {
}