# v0 — estrutura encontrada no início desta implementação

Este registro foi produzido a partir do código existente, incluindo as alterações locais de acesso aos atributos de `Aluno` e `Usuario`. Não representa um diagrama previamente entregue em aula: o repositório não continha versões UML anteriores nem feedback docente. O código tinha entidades parciais e um serviço de cadastro ainda sem retorno; o frontend continha a página inicial do template.

```mermaid
classDiagram
    class Usuario {
        String id
        String unico
        String cpf
        TipoUsuario tipo
        String nome
        String sobrenome
        UsuarioStatus status
        String email
        String password
        String telefone
    }
    class Aluno {
        String id
        AlunoStatus status
        String usuarioId
        String cursoId
    }
    class Curso {
        String id
        String nome
        Integer creditos
        Turno turno
        List~String~ idDisciplinas
    }
    class Disciplina {
        String id
        DisciplinasStatus status
        String nome
        List~String~ idAlunos
    }
    class AlunoService {
        create(CreateAlunoRequest) AlunoResponse
        createUnicoID(String) String
    }
    Aluno --> Usuario : usuarioId
    Aluno --> Curso : cursoId
    Curso --> Disciplina : idDisciplinas
    Disciplina --> Aluno : idAlunos
    AlunoService --> Aluno
    AlunoService --> Usuario
```

A v1 separa o catálogo `Disciplina` da `Oferta` de cada semestre, substitui o vetor de alunos na disciplina por `Matricula`, acrescenta período, sessão e outbox de cobrança. Os acessores e o gerador de identificador existentes foram aproveitados e o cadastro foi concluído. O README apresenta o modelo final e a justificativa dessas mudanças.
