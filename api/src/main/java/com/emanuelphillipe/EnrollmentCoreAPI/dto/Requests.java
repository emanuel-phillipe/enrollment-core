package com.emanuelphillipe.EnrollmentCoreAPI.dto;

import com.emanuelphillipe.EnrollmentCoreAPI.model.*;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public final class Requests {

  private Requests() {}

  public record Login(@NotBlank String login, @NotBlank String senha) {}

  public record Pessoa(
    @NotBlank String nome,
    @NotBlank String sobrenome,
    @NotBlank @Email String email,
    @NotBlank @Pattern(regexp = "[0-9]{11}") String cpf,
    String telefone,
    @NotBlank @Size(min = 8, max = 72) String senha,
    @NotNull TipoUsuario tipo,
    String cursoId
  ) {}

  public record CursoInput(
    @NotBlank String nome,
    @NotNull @Min(1) Integer creditos,
    @NotNull Turno turno
  ) {}

  public record DisciplinaInput(@NotBlank String nome) {}

  public record PeriodoInput(
    @NotBlank String nome,
    @NotNull Instant inicio,
    @NotNull Instant fim
  ) {}

  public record OfertaInput(
    @NotBlank String cursoId,
    @NotBlank String disciplinaId,
    @NotBlank String professorId,
    @Min(1) int creditos
  ) {}

  public record Escolhas(
    @NotNull @Size(max = 4) List<@NotBlank String> obrigatorias,
    @NotNull @Size(max = 2) List<@NotBlank String> alternativas
  ) {}
}
