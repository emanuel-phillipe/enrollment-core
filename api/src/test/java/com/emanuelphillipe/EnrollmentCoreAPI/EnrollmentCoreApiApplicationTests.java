package com.emanuelphillipe.EnrollmentCoreAPI;

import static org.junit.jupiter.api.Assertions.*;

import com.emanuelphillipe.EnrollmentCoreAPI.dto.Requests;
import com.emanuelphillipe.EnrollmentCoreAPI.service.MatriculaService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class EnrollmentCoreApiApplicationTests {

  @Test
  void aceitaQuatroObrigatoriasEDuasAlternativas() {
    assertDoesNotThrow(() ->
      MatriculaService.validarEscolhas(
        new Requests.Escolhas(List.of("a", "b", "c", "d"), List.of("e", "f"))
      )
    );
  }

  @Test
  void aceitaCancelamentoTotal() {
    assertDoesNotThrow(() ->
      MatriculaService.validarEscolhas(
        new Requests.Escolhas(List.of(), List.of())
      )
    );
  }

  @Test
  void rejeitaLimitesEDuplicidades() {
    for (Requests.Escolhas e : List.of(
      new Requests.Escolhas(List.of("a", "b", "c", "d", "e"), List.of()),
      new Requests.Escolhas(List.of("a"), List.of("b", "c", "d")),
      new Requests.Escolhas(List.of("a", "a"), List.of()),
      new Requests.Escolhas(List.of("a"), List.of("a")),
      new Requests.Escolhas(List.of(), List.of("a"))
    ))
      assertThrows(ResponseStatusException.class, () ->
        MatriculaService.validarEscolhas(e)
      );
  }
}
