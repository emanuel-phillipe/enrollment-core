<p align="center"><img src="docs/assets/logo.svg" alt="EnrollmentCore" width="390"></p>

# EnrollmentCore — Sistema de Matrículas

Portal acadêmico para organizar currículos semestrais, realizar matrículas e consultar turmas. Projeto do Laboratório 03 de Desenvolvimento e Integração de Aplicações Web, Engenharia de Software — PUC Minas. Professor: João Paulo Carneiro Aramuni.

## Status e navegação

Protótipo full stack implementado. A execução requer um MongoDB com suporte a transações (Atlas ou replica set local). O serviço externo de cobrança é configurável; há um receptor de demonstração no repositório. A validação realizada está descrita em [Testes](#testes). Não há implantação pública incluída.

- [Sobre e funcionalidades](#sobre-e-funcionalidades)
- [Requisitos e histórias de usuário](#requisitos-e-histórias-de-usuário)
- [Tecnologias](#tecnologias)
- [Modelagem e arquitetura](#modelagem-e-arquitetura)
- [Instalação e execução](#instalação-e-execução)
- [API](#api)
- [Integração com cobranças](#integração-com-cobranças)
- [Testes](#testes)
- [Demonstração](#demonstração)
- [Estrutura e evolução](#estrutura-e-evolução)
- [Limites do protótipo](#limites-do-protótipo)
- [Referências](#referências)

## Sobre e funcionalidades

A secretaria cadastra alunos, professores e outros funcionários, mantém cursos e disciplinas, planeja a oferta de cada semestre, abre e encerra períodos de matrícula. Alunos escolhem suas disciplinas dentro do período permitido. Professores consultam exclusivamente os alunos das ofertas sob sua responsabilidade.

O frontend usa dados reais da API. Não há fallback para dados fictícios quando o servidor falha. A carga de demonstração é opcional e persiste no MongoDB como qualquer outro cadastro.

### Regras de negócio

1. Todos os perfis exigem login por e-mail ou identificador institucional e senha. As permissões são verificadas no servidor.
2. Cada curso possui nome, créditos totais, turno e disciplinas vinculadas. As ofertas vinculam curso, disciplina, professor, créditos e semestre.
3. A seleção permite **até 4 obrigatórias e até 2 alternativas**, sem duplicações entre os grupos. Uma seleção não vazia precisa de pelo menos uma obrigatória. Listas vazias representam cancelamento total de uma matrícula existente.
4. A matrícula e o cancelamento só são permitidos com período `ABERTO` e horário `início <= agora < fim`. As datas são persistidas como instantes UTC e exibidas no horário local do navegador.
5. Somente obrigatórias ocupam vagas. Ao atingir **60 alunos**, novas matrículas obrigatórias são rejeitadas. Um cancelamento libera a vaga enquanto o período estiver aberto.
6. Alternativas ficam registradas como opções de reserva, sem vaga e sem cobrança. **Não há promoção automática**, porque o roteiro não define prioridades nem regras de substituição. Esta é uma decisão explícita do protótipo.
7. Ao encerrar o período, ofertas com **3 a 60 alunos** tornam-se `ATIVA`; ofertas com **0 a 2** tornam-se `CANCELADA` e saem das seleções vigentes. As revisões de cobrança preservam as escolhas anteriores e notificam a nova seleção. Alternativas de turmas canceladas também são removidas.
8. O encerramento ocorre por comando da secretaria ou automaticamente após o prazo. O agendador verifica a cada 10 segundos e recupera períodos expirados após reinicialização. Mesmo antes dessa rotina, o prazo já bloqueia novas alterações.
9. O currículo é alterável apenas em `PLANEJADO`. Depois da abertura, as ofertas são preservadas para manter a integridade das matrículas.
10. Cada alteração efetiva na seleção gera, na mesma transação, uma notificação persistida para o sistema de cobranças. Repetir a mesma seleção não cria outra revisão. Cancelamentos e encerramento também atualizam cobranças quando necessário.
11. A oferta pertence a um único professor. Um professor não pode consultar alunos de turmas de outro professor.
12. Pessoas podem ser editadas e ativadas/inativadas. A edição exige redefinição de senha; o perfil é preservado. A secretaria não pode inativar a própria conta. Aluno com histórico não pode trocar de curso neste protótipo.

## Requisitos e histórias de usuário

| ID | História de usuário | Critério de aceite / implementação |
|---|---|---|
| HU01 | Como usuário, quero entrar e sair para acessar minhas funções com segurança. | Credenciais válidas geram sessão de 8h; logout revoga token; senha incorreta retorna 401. `AuthService`, tela de login. |
| HU02 | Como secretaria, quero manter alunos e professores para organizar os registros acadêmicos. | Cadastro, edição, ativação e inativação; e-mail e CPF únicos; senha com hash. Tela Pessoas, `CatalogoService`. |
| HU03 | Como secretaria, quero manter cursos para definir nome, créditos e disciplinas do curso. | Curso com créditos positivos e turno; disciplinas vinculadas pelas ofertas. Tela Cursos. |
| HU04 | Como secretaria, quero manter disciplinas para compor os currículos. | Cadastro e edição do catálogo sem misturar a disciplina com a turma de um semestre. Tela Disciplinas. |
| HU05 | Como secretaria, quero gerar o currículo de cada semestre para definir disciplinas e professores. | Ofertas únicas por período/curso/disciplina, apenas no planejamento. Tela Currículo e períodos. |
| HU06 | Como secretaria, quero abrir períodos com datas para controlar quando alunos podem alterar matrículas. | Currículo não vazio; data final posterior à inicial; API confere status e prazo em todas as alterações. |
| HU07 | Como aluno, quero selecionar obrigatórias e alternativas para planejar o semestre. | Até 4+2 escolhas distintas, dentro do meu curso e com vaga nas obrigatórias. Tela Minhas matrículas. |
| HU08 | Como aluno, quero cancelar matrículas durante o período para ajustar minha seleção. | Remoção parcial ou cancelamento total, liberação da vaga e nova revisão de cobrança. |
| HU09 | Como universidade, quero limitar as turmas a 60 alunos para respeitar sua capacidade. | Contagem e gravação na mesma transação; disputa simultânea pela última vaga nunca confirma o 61º aluno. |
| HU10 | Como secretaria, quero encerrar o período para confirmar somente turmas com pelo menos 3 alunos. | Turmas abaixo do mínimo são canceladas, seleções e cobranças atualizadas atomicamente. |
| HU11 | Como professor, quero consultar os alunos de minhas disciplinas para acompanhar minhas turmas. | Lista com identificador, nome e e-mail; outras turmas retornam 403. Tela Minhas turmas. |
| HU12 | Como sistema de cobranças, quero receber a seleção do semestre para atualizar as disciplinas cobradas. | Outbox durável, chave de idempotência, revisão crescente, reenvio após falha. |
| HU13 | Como aluno, quero consultar o histórico e as notificações para acompanhar o registro da minha matrícula. | Consulta apenas das minhas seleções e eventos. Tela Histórico e cobranças. |

## Tecnologias

| Camada | Tecnologia |
|---|---|
| API | Java **25**, Spring Boot **4.0.10**, Spring MVC, Spring Security, Bean Validation |
| Persistência | MongoDB Atlas / MongoDB replica set, Spring Data MongoDB, transações multi-documento |
| Build backend | Maven Wrapper |
| Frontend | React 19, TypeScript, Vite 8, TanStack Router |
| Estilos | Tailwind CSS 4, layout responsivo, ícones SVG locais |
| Autenticação | BCrypt, tokens opacos aleatórios de 256 bits, hash SHA-256 do token persistido |
| Testes | JUnit 5, Spring Boot Test, MockMvc, MongoDB real isolado |
| Documentação | Markdown, Mermaid e PlantUML versionados |

As versões exatas das dependências estão em `api/pom.xml` e `frontend/package-lock.json`.

## Modelagem e arquitetura

### Casos de uso

Os atores humanos são aluno, professor e secretaria; os atores externos são o agendador e o sistema de cobranças. Todo caso de uso humano, exceto entrar, exige sessão válida. A fonte UML completa está em [casos-de-uso.puml](docs/diagramas/v1/casos-de-uso.puml); o quadro abaixo permite a leitura diretamente no GitHub.

```mermaid
flowchart LR
    A[Aluno] --> U1([Autenticar e sair])
    P[Professor] --> U1
    S[Secretaria] --> U1
    A --> U2([Consultar currículo e histórico])
    A --> U3([Selecionar e cancelar matrículas])
    P --> U4([Consultar alunos das próprias turmas])
    S --> U5([Manter pessoas, cursos e disciplinas])
    S --> U6([Planejar currículo e abrir período])
    S --> U7([Encerrar período e avaliar turmas])
    S --> U8([Acompanhar cobranças])
    G[Agendador] --> U7
    U3 --> U9([Registrar notificação de cobrança])
    U7 --> U9
    G --> U10([Entregar notificações pendentes])
    U9 --> O[(Outbox)]
    O --> U10
    U10 --> C[Sistema de cobranças]
```

### Classes de domínio e serviços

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
        String usuarioId
        String cursoId
        AlunoStatus status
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
        String nome
    }
    class Periodo {
        String id
        String nome
        Instant inicio
        Instant fim
        Status status
        long revisao
    }
    class Oferta {
        String id
        String periodoId
        String cursoId
        String disciplinaId
        String professorId
        int creditos
        Status status
    }
    class Matricula {
        String id
        String alunoId
        String periodoId
        List~String~ obrigatorias
        List~String~ alternativas
        long revisao
        Instant atualizadaEm
    }
    class Sessao {
        String id
        String usuarioId
        Instant expiraEm
    }
    class EventoCobranca {
        String id
        String matriculaId
        String alunoId
        String periodoId
        long revisao
        List~String~ ofertas
        Instant criadoEm
        Status status
        int tentativas
        Instant proximaTentativa
        String erro
    }
    class AuthService {
        login(login, senha) LoginResult
        authenticate(token) Usuario
        logout(token) void
    }
    class AlunoService {
        create(request) AlunoResponse
        createUsuario(request) Usuario
        createUnicoID(nome) String
    }
    class CatalogoService {
        pessoa(request) Usuario
        editarPessoa(id, request) Usuario
        statusPessoa(id, atual) Usuario
        curso(id, request) Curso
        disciplina(id, request) Disciplina
        periodo(request) Periodo
        oferta(periodoId, request) Oferta
        removerOferta(id) void
    }
    class MatriculaService {
        salvar(usuario, periodoId, escolhas) Matricula
        abrir(id) Periodo
        encerrar(id) Periodo
        inscritos(ofertaId) long
        lock(periodoId) Periodo
    }
    class RotinasService {
        encerrarExpirados() void
        enviarCobrancas() void
    }
    Usuario "1" -- "0..1" Aluno : perfil acadêmico
    Usuario "1" -- "0..*" Sessao : autenticação
    Curso "1" -- "0..*" Aluno : pertence
    Curso "0..*" -- "0..*" Disciplina : catálogo vinculado
    Periodo "1" -- "0..*" Oferta : currículo
    Curso "1" -- "0..*" Oferta
    Disciplina "1" -- "0..*" Oferta
    Usuario "1" -- "0..*" Oferta : professor responsável
    Aluno "1" -- "0..*" Matricula
    Periodo "1" -- "0..*" Matricula
    Matricula "0..*" --> "0..4" Oferta : obrigatórias
    Matricula "0..*" --> "0..2" Oferta : alternativas
    Matricula "1" -- "0..*" EventoCobranca : revisões
    AuthService --> Usuario
    AuthService --> Sessao
    CatalogoService --> AlunoService
    CatalogoService --> MatriculaService
    MatriculaService --> Periodo
    MatriculaService --> Matricula
    MatriculaService --> EventoCobranca
    RotinasService --> MatriculaService
    RotinasService --> EventoCobranca
```

Professores e funcionários são usuários identificados pelo enum `TipoUsuario`, sem subclasses vazias. Alunos possuem um documento acadêmico adicional. As listas da matrícula guardam IDs de **ofertas**, não IDs do catálogo. A quantidade mínima/máxima e o estado ativo pertencem à oferta do semestre. `password` é exclusivamente um hash e nunca é serializado para o cliente.

### Arquitetura em camadas

```mermaid
flowchart TB
    UI[React + Vite + Tailwind] -->|HTTP JSON + Bearer| SEC[SecurityFilterChain]
    SEC --> AUTH[AuthService]
    SEC --> API[ApiController + DTOs validados]
    API --> CAT[CatalogoService / AlunoService]
    API --> MAT[MatriculaService]
    CAT --> DATA[MongoTemplate / repositories]
    MAT --> DATA
    AUTH --> DATA
    DATA --> DB[(MongoDB Atlas ou replica set)]
    JOB[RotinasService / agendador] --> MAT
    JOB --> DATA
    JOB -->|POST + Idempotency-Key| BILL[Sistema externo de cobranças]
    ERR[ApiExceptionHandler] -.-> API
```

A API é stateless em relação ao servidor HTTP: as sessões revogáveis ficam no MongoDB. O token original permanece apenas na memória da página e expira em oito horas; recarregar a página exige novo login. Não há cookie de autenticação, Basic Auth nem armazenamento de senha no navegador. CSRF fica desativado porque toda requisição autenticada depende de um cabeçalho Bearer explícito. CORS permite somente as origens configuradas.

Todas as mutações de matrícula, publicação/remoção de ofertas e encerramento usam `MongoTransactionManager`. A alteração de `Periodo.revisao` funciona como ponto comum de escrita: transações concorrentes entram em conflito, evitando ultrapassar vagas ou confirmar matrícula durante o encerramento. Um conflito retorna **409** e o cliente deve atualizar os dados e repetir. O bloqueio é por período, uma escolha simples e conservadora para o porte deste protótipo.

### Sequência de matrícula e cobrança

```mermaid
sequenceDiagram
    actor A as Aluno
    participant UI as React
    participant API as API / Segurança
    participant S as MatriculaService
    participant DB as MongoDB
    participant J as RotinasService
    participant C as Cobranças
    A->>UI: Selecionar disciplinas e salvar
    UI->>API: PUT matrícula + Bearer
    API->>API: Autenticar, autorizar e validar DTO
    API->>S: salvar(usuario, período, escolhas)
    S->>DB: Iniciar transação e incrementar revisão do período
    S->>DB: Ler período, aluno, ofertas e ocupação
    alt Prazo, limites, curso ou vagas inválidos
        S->>DB: Rollback
        S-->>UI: 400 ou 409 sem notificação
    else Seleção válida
        S->>DB: Salvar seleção e inserir evento de cobrança
        S->>DB: Commit atômico
        S-->>UI: Matrícula salva
        J->>DB: Reservar evento pendente com prazo de processamento
        J->>C: POST seleção completa + eventoId + revisão
        alt Resposta 2xx
            J->>DB: Marcar ENVIADO
        else Falha ou indisponibilidade
            J->>DB: Manter PENDENTE e agendar reenvio
        end
    end
```

### Estados do período e da oferta

```mermaid
stateDiagram-v2
    [*] --> PLANEJADO: criar período
    PLANEJADO --> ABERTO: publicar currículo não vazio
    ABERTO --> ENCERRADO: secretaria ou fim do prazo
    ENCERRADO --> [*]
    note right of PLANEJADO
        Permite adicionar e remover ofertas.
    end note
    note right of ABERTO
        Matrícula depende também das datas.
        Oferta em INSCRICOES_ABERTAS.
        Ao atingir 60 alunos, bloqueia novas vagas.
    end note
    note right of ENCERRADO
        Oferta com 3 ou mais: ATIVA.
        Oferta com menos de 3: CANCELADA.
        Não permite reabertura ou alteração de matrícula.
    end note
```

### Modelo de persistência

| Coleção | Referências e índices |
|---|---|
| `usuarios` | `_id`; índices únicos de `unico`, `cpf` e `email`; e-mails normalizados para minúsculas. |
| `alunos` | `usuarioId` único; `cursoId`; um registro acadêmico por usuário aluno. |
| `cursos` | `idDisciplinas` relaciona o catálogo já vinculado por ofertas, inclusive históricas. |
| `disciplinas` | Identidade e nome da disciplina; sem ocupação global. |
| `periodos` | Datas, estado e revisão para serializar alterações concorrentes. |
| `ofertas` | Índice único `(periodoId, cursoId, disciplinaId)`; `professorId` referencia usuário professor. |
| `matriculas` | Índice único `(alunoId, periodoId)`; até 4+2 IDs de ofertas; seleções e revisão atual. |
| `sessoes` | `_id` é SHA-256 do token; `expiraEm` tem índice TTL; expiração também conferida pela API. |
| `eventos_cobranca` | Seleção completa por revisão; índice de `(status, proximaTentativa)` para entrega. |

Referências são IDs simples. A API valida os vínculos; não há chaves estrangeiras no MongoDB. As coleções e os índices são preparados no início da aplicação, antes das primeiras transações. Não remova documentos diretamente pelo banco: o protótipo preserva o histórico usando inativação de pessoas.

## Instalação e execução

### Pré-requisitos

- JDK **25** (`java -version`).
- Node.js **22.12+** ou **24+**, npm e conexão para baixar dependências.
- MongoDB Atlas com usuário de banco, IP liberado e acesso ao banco escolhido; ou Docker Compose para o replica set local abaixo.
- Maven é obtido pelo wrapper (`bash mvnw` em Linux/macOS, `mvnw.cmd` em Windows).

### Banco de dados

**Atlas (destino proposto pelo roteiro):** crie o banco `enrollment_core`, cadastre um usuário com acesso de leitura/escrita e copie a URI de conexão. Defina `MONGODB_URI` no ambiente do processo da API. Use senha codificada para URL na URI; não versionar credenciais. Atlas já oferece suporte a transações.

```bash
export MONGODB_URI='mongodb+srv://USUARIO:SENHA@SEU_CLUSTER/enrollment_core?retryWrites=true&w=majority'
```

**Alternativa local para desenvolver e testar:** na raiz do repositório:

```bash
docker compose up -d --wait
export MONGODB_URI='mongodb://localhost:27017/enrollment_core?replicaSet=rs0'
```

O Compose inicializa `rs0` pelo healthcheck e expõe o banco apenas em loopback. É destinado à API executada no host. Um MongoDB standalone não executa as transações exigidas. `docker compose down` para os serviços e preserva os dados; evite `down -v` se quiser manter os cadastros.

### Variáveis de ambiente

| Variável | Padrão | Uso |
|---|---|---|
| `MONGODB_URI` | `mongodb://localhost:27017/enrollment_core?replicaSet=rs0` | URI do Atlas ou replica set. |
| `APP_BOOTSTRAP_EMAIL` | `secretaria@universidade.local` | E-mail da primeira conta de secretaria. |
| `APP_BOOTSTRAP_PASSWORD` | vazio | Obrigatória no primeiro início com banco vazio, mínimo 8 caracteres e até 72 bytes UTF-8. |
| `APP_SEED_DEMO` | `false` | Carga demonstrativa apenas em banco vazio; usar somente no desenvolvimento. |
| `CORS_ORIGINS` | `http://localhost:3000` | Origens permitidas separadas por vírgula. |
| `PORT` | `8080` | Porta da API. |
| `BILLING_URL` | vazio | Endpoint POST de cobranças. Sem URL, eventos permanecem pendentes. |
| `BILLING_SECRET` | vazio | Bearer enviado ao receptor, caso configurado. |
| `VITE_API_URL` | `/api` | Base da API no frontend, definida no build. |
| `MONGODB_TEST_URI` | ausente | Habilita testes de integração em banco terminado em `_test`. |

O arquivo `api/src/main/resources/application.yml` contém os padrões e referências ao ambiente; `application.properties.example` é uma referência equivalente. **Não é necessário copiar o exemplo.** Um antigo `application.properties` local tem precedência sobre o YAML e deve ser revisado ou removido se apontar para configuração diferente. Spring Boot não lê `.env` da raiz automaticamente; exporte as variáveis no terminal ou configure-as na IDE. O Vite lê `frontend/.env` e há um `.env.example` versionado.

### Backend — terminal 1

```bash
cd api
export APP_BOOTSTRAP_PASSWORD='DefinaUmaSenhaForteAqui'
bash mvnw spring-boot:run
```

Acesse a API em `http://localhost:8080/api`. Em banco vazio, uma conta de secretaria é criada uma única vez. Em banco existente, reiniciar não troca senhas nem duplica usuários. Faça login no frontend com o e-mail configurado e a senha escolhida. Cadastros seguintes são realizados pela tela Pessoas.

### Frontend — terminal 2

```bash
cd frontend
npm ci
npm run dev
```

Abra [o portal local](http://localhost:3000). O proxy do Vite encaminha `/api` para `http://localhost:8080`. Se a porta da API mudar, ajuste `frontend/vite.config.ts` ou configure `VITE_API_URL` e CORS.

### Demonstração com dados de exemplo

Em um **banco novo**, além da configuração anterior, defina antes de iniciar a API:

```bash
export APP_SEED_DEMO=true
```

A carga cria um curso, sete disciplinas/ofertas, um professor e três alunos. O período `2027.1` começa uma hora antes da carga e termina 30 dias depois. Três alunos são inicialmente inscritos em três disciplinas, permitindo demonstrar o limiar de ativação.

| Perfil | Login | Senha |
|---|---|---|
| Secretaria | Valor de `APP_BOOTSTRAP_EMAIL` | Valor de `APP_BOOTSTRAP_PASSWORD` |
| Aluno principal | `aluno@universidade.local` | A mesma senha configurada na carga |
| Professor | `professor@universidade.local` | A mesma senha configurada na carga |
| Outros alunos | `aluno1@universidade.local`, `aluno2@universidade.local` | A mesma senha configurada na carga |

CPFs e dados da carga são fictícios. Desative `APP_SEED_DEMO` fora da demonstração. A carga não é reaplicada em bancos com usuários e não substitui registros existentes.

### Build e implantação

```bash
cd api
bash mvnw verify
# JAR: target/EnrollmentCoreAPI-0.0.1-SNAPSHOT.jar
java -jar target/EnrollmentCoreAPI-0.0.1-SNAPSHOT.jar
```

```bash
cd frontend
npm run typecheck
npm run build
npm run preview
```

`preview` serve apenas a distribuição estática e **não usa o proxy de desenvolvimento**. Para esse modo, faça o build com `VITE_API_URL=http://localhost:8080/api` e inclua `http://localhost:4173` em `CORS_ORIGINS`, ou use um servidor com proxy `/api`.

Para implantação, execute o JAR em ambiente Java 25 e publique `frontend/dist` em servidor estático com fallback para `index.html` e proxy `/api` (ou URL absoluta com CORS). Use HTTPS, MongoDB Atlas e variáveis de ambiente do provedor. Nenhum segredo deve ser colocado em variáveis `VITE_*`, pois elas são públicas no bundle. O projeto não foi publicado automaticamente.

## API

Base: `/api`. Corpo e resposta em JSON. Envie `Authorization: Bearer TOKEN` após o login. Datas de entrada usam ISO 8601 com offset, por exemplo `2027-01-05T08:00:00-03:00`. O controlador está em `ApiController` e os DTOs validados em `Requests`.

| Método e rota | Perfil | Operação / corpo |
|---|---|---|
| `POST /auth/login` | Público | `{ "login": "email ou identificador", "senha": "..." }`; retorna `token`, `usuario`, `expiraEm`. |
| `GET /auth/me` | Qualquer autenticado | Usuário atual sem hash de senha. |
| `POST /auth/logout` | Qualquer autenticado | Revoga a sessão corrente. |
| `GET /painel` | Qualquer autenticado | Dados de leitura filtrados por perfil; professor recebe só suas ofertas; aluno só suas matrículas, cobranças e ofertas do curso. Catálogos e períodos são compartilhados. |
| `POST /admin/usuarios` | Secretaria | `nome`, `sobrenome`, `email`, `cpf`, `telefone`, `senha`, `tipo`, `cursoId` (obrigatório para ALUNO). |
| `PUT /admin/usuarios/{id}` | Secretaria | Mesmo corpo; redefine senha e preserva perfil. |
| `POST /admin/usuarios/{id}/status` | Secretaria | Alterna ativo/inativo, sem corpo. |
| `POST /admin/cursos` | Secretaria | `{ "nome": "...", "creditos": 240, "turno": "NOITE" }`. |
| `PUT /admin/cursos/{id}` | Secretaria | Mesmo corpo de criação. |
| `POST /admin/disciplinas` | Secretaria | `{ "nome": "Desenvolvimento Web" }`. |
| `PUT /admin/disciplinas/{id}` | Secretaria | Mesmo corpo de criação. |
| `POST /admin/periodos` | Secretaria | `{ "nome": "2027.1", "inicio": "...", "fim": "..." }`. |
| `POST /admin/periodos/{id}/ofertas` | Secretaria | `cursoId`, `disciplinaId`, `professorId`, `creditos`. |
| `DELETE /admin/ofertas/{id}` | Secretaria | Remove oferta no planejamento. |
| `POST /admin/periodos/{id}/abrir` | Secretaria | Publica o currículo; aceita início futuro, respeitado na matrícula. |
| `POST /admin/periodos/{id}/encerrar` | Secretaria | Encerra e avalia turmas; repetir não duplica eventos. |
| `PUT /aluno/periodos/{id}/matricula` | Aluno | `{ "obrigatorias": ["oferta-id"], "alternativas": [] }`; substitui a seleção inteira. |
| `DELETE /aluno/periodos/{id}/matricula` | Aluno | Cancela a seleção inteira durante o prazo. |
| `GET /professor/ofertas/{id}/alunos` | Professor responsável | Lista identificador, nome e e-mail dos inscritos em obrigatórias. |

Respostas de erro trazem `message`; erros de validação podem trazer `fields`. Códigos: **400** dados inválidos, **401** credencial/sessão inválida, **403** perfil ou turma sem permissão, **404** referência inexistente, **409** duplicação, conflito de regras, período fechado, turma cheia ou concorrência. A interface exibe a mensagem e preserva a seleção não salva em caso de erro. Não há dependência de Swagger; o contrato acima corresponde aos endpoints implementados.

Exemplo de matrícula autenticada:

```bash
curl -X PUT 'http://localhost:8080/api/aluno/periodos/PERIODO_ID/matricula' \
  -H 'Authorization: Bearer SEU_TOKEN' \
  -H 'Content-Type: application/json' \
  -d '{"obrigatorias":["OFERTA_ID"],"alternativas":[]}'
```

## Integração com cobranças

O roteiro não fornece contrato ou endereço de um sistema de cobranças real. A implementação usa um adaptador HTTP configurável e uma outbox no MongoDB. O evento é salvo junto com a matrícula; falhas de entrega não causam perda da seleção. Não há cálculo de valores, pagamento ou simulação de pagamento aprovado.

Para demonstrar a integração:

```bash
python3 scripts/billing-demo.py
# Em outro terminal, antes de iniciar a API:
export BILLING_URL='http://localhost:8090/cobrancas'
```

O receptor é apenas de desenvolvimento, guarda o estado em memória e não exige autenticação. Para um receptor real, configure também `BILLING_SECRET` conforme seu contrato.

O worker envia um POST com `Content-Type: application/json`, cabeçalho `Idempotency-Key: eventoId` e, se configurado, `Authorization: Bearer BILLING_SECRET`:

```json
{
  "eventoId": "uuid",
  "matriculaId": "uuid",
  "alunoId": "uuid",
  "periodoId": "uuid",
  "revisao": 2,
  "ofertas": ["uuid-da-oferta-obrigatoria"]
}
```

`ofertas` é a seleção completa substituta. Lista vazia cancela a cobrança daquele semestre. O receptor precisa deduplicar por `eventoId` e aplicar somente uma `revisao` maior que a última da matrícula, pois retries ou múltiplas instâncias podem entregar eventos fora de ordem. A semântica é **pelo menos uma vez**, não exatamente uma vez.

O worker reserva o evento por 60 segundos, usa timeout HTTP de 5 segundos e considera sucesso apenas status 2xx. Em falha, persiste a pendência e agenda nova tentativa após `min(3600, 30 × tentativas)` segundos; o agendador verifica a cada 10 segundos. Sem `BILLING_URL`, nada é marcado como enviado. A tela Cobranças mostra status, revisão, tentativas e falhas. O status ENVIADO indica recebimento HTTP, não pagamento.

## Testes

### Sem banco

```bash
cd api
bash mvnw test
```

Executa três testes unitários das regras de escolha. Os testes de integração são ignorados se `MONGODB_TEST_URI` estiver ausente; isso evita depender de um banco externo para a verificação básica.

### Integração com banco real isolado

```bash
cd api
export MONGODB_TEST_URI='mongodb://localhost:27017/enrollment_core_test?replicaSet=rs0'
bash mvnw verify
```

**Use exclusivamente banco de teste:** a suíte limpa todas as coleções do banco informado antes de cada cenário. A URI deve conter um nome terminado em `_test`, validado antes da conexão de teste. Nunca aponte para dados que deseja preservar.

Os nove testes de integração verificam:

- login correto/incorreto, ausência de senha nas respostas, hash persistido, expiração temporal e revogação de sessão;
- autorização por perfil, isolamento da lista de pessoas e acesso às turmas do próprio professor;
- matrícula com 4+2 escolhas, validação dos limites e duplicidades, cancelamento e geração de outbox;
- limiar de três alunos, cancelamento das demais ofertas, ajuste das seleções e encerramento idempotente;
- concorrência de dois alunos pela 60ª vaga e rejeição do 61º;
- bloqueio por prazo e por curso, sem geração de evento para operações rejeitadas;
- validação de cadastro, duplicidade de e-mail e invalidação do acesso de usuário inativo;
- resposta 503 do receptor mantendo pendência e reenvio posterior com sucesso 204 e chave de idempotência;
- encerramento de período expirado pelo agendador.

Frontend:

```bash
cd frontend
npm run typecheck
npm run build
npm run format
```

Validação executada nesta entrega: Java 25, Spring Boot 4.0.10, **MongoDB local com replica set** e banco isolado; três testes unitários e nove testes de integração. TypeScript e build de produção verificados. No navegador foram conferidos login/saída dos três perfis, gravação e histórico de matrícula, consulta de alunos pelo professor, criação de curso pela secretaria e layout em tela de 390 px. Atlas exige a URI e as credenciais do responsável; a conexão com um cluster Atlas não foi presumida nem criada automaticamente. Os relatórios do Maven ficam em `api/target/surefire-reports` (não versionados).

## Demonstração

1. Inicie banco, API e frontend; opcionalmente use a carga de demonstração em banco vazio.
2. Entre como secretaria. Confira Pessoas, Cursos e Disciplinas. Crie um período com prazo atual, adicione ofertas e abra as inscrições.
3. Entre como aluno. Selecione até quatro obrigatórias e duas alternativas e salve. Confira o histórico e a notificação de cobrança. Remova uma escolha ou cancele toda a seleção durante o prazo.
4. Entre como professor. Abra uma turma e consulte os alunos; disciplinas de outros professores não são acessíveis pela API.
5. Retorne à secretaria e encerre o período. Na carga de demonstração, as três primeiras disciplinas têm três alunos; as restantes, sem inscrições obrigatórias suficientes, serão canceladas.
6. Execute o receptor de cobranças e configure `BILLING_URL`; confira os eventos mudando de PENDENTE para ENVIADO. Pare o receptor para observar o reenvio sem perda de matrícula.

## Estrutura e evolução

```text
enrollment-core/
├── api/
│   ├── pom.xml                         # Java 25 / Spring Boot 4.0.x
│   └── src/
│       ├── main/java/.../
│       │   ├── configuration/          # Segurança, transações, índices e bootstrap
│       │   ├── controller/             # API e tratamento de erros
│       │   ├── dto/                    # Entradas validadas e respostas
│       │   ├── model/                  # Documentos e enums
│       │   ├── repository/             # Repositórios de usuário/aluno
│       │   └── service/                # Regras, autenticação e integração
│       ├── main/resources/             # Configuração por ambiente
│       └── test/java/.../              # Testes unitários e de integração
├── frontend/
│   ├── src/api.ts                      # Cliente HTTP e tipos
│   ├── src/routes/                     # Portal por perfil e login
│   ├── src/styles.css                  # Tailwind e padrões visuais
│   └── vite.config.ts                  # React, Tailwind e proxy
├── docs/
│   ├── LAB03_Instrucoes_Desenvolvimento.md
│   ├── assets/                         # Identidade e imagens
│   └── diagramas/
│       ├── v0/                         # Registro da estrutura inicial encontrada
│       └── v1/                         # Modelos da implementação final
├── scripts/billing-demo.py             # Receptor demonstrativo
├── compose.yaml                        # Replica set local
└── README.md
```

### Atualização dos modelos

| Versão | Estado / mudança | Motivo |
|---|---|---|
| [v0](docs/diagramas/v0/analise-inicial.md) | Registro da estrutura inicial: usuário, aluno, curso e disciplina; cadastro parcial; frontend do template. | Preservar a referência real do código recebido. Não havia diagramas anteriores no repositório. |
| [v1](docs/diagramas/v1) | Casos de uso, classes, arquitetura, sequência e estados correspondentes ao código final. | Cobrir os requisitos do roteiro e permitir comparar modelo e implementação. |
| v1 — autenticação | Concluído cadastro de aluno e removido campo de senha da resposta. BCrypt, sessão revogável e autorização por perfil. | Login obrigatório e separação de acessos. |
| v1 — domínio | Criadas `Periodo`, `Oferta` e `Matricula`. Removido estado global/lista de alunos de `Disciplina`. | Uma mesma disciplina pode existir em vários semestres e ter diferentes professores, vagas e estados. |
| v1 — consistência | Transações, índices únicos e escrita compartilhada na revisão do período. | Evitar duplicidade e excesso de capacidade em concorrência. |
| v1 — integração | Criados `EventoCobranca`, worker de entrega e receptor demonstrativo. | Notificar cobranças sem perder matrícula quando o serviço externo falha. |
| v1 — stack | Java 17 ajustado para 25; Spring Boot 4.2.0 ajustado para 4.0.10. | Alinhar o código recebido à stack explicitamente solicitada no roteiro. |
| v1 — interface | React consumindo a API, Tailwind e telas dos três perfis. | Tornar os fluxos principais utilizáveis para apresentação. |

Os diagramas Mermaid deste README também estão em arquivos `.mmd` em `docs/diagramas/v1`. O caso de uso UML tem fonte PlantUML. Alterações futuras devem atualizar esses modelos junto com o código. Não foi inventado feedback docente nem histórico de versões anteriores à estrutura recebida.

## Limites do protótipo

- Até quatro obrigatórias e duas alternativas foi interpretado como limite por aluno/semestre; não se exige preencher todas as vagas para salvar. Alternativas não são promovidas automaticamente.
- Cobrança é uma integração por notificação. O enunciado não define valores, pagamento, bolsas, vencimentos ou contrato externo; esses itens não foram presumidos.
- Não foram incluídos recuperação de senha por e-mail, autoinscrição de usuários, horários/pré-requisitos, troca de curso com histórico ou reabertura de período.
- CPF é validado pelo formato de 11 dígitos e unicidade; não há consulta cadastral externa ou validação de dígitos verificadores.
- `AlunoStatus.PENDENTE_PAGAMENTO` indica seleção com disciplinas, sem afirmar que o sistema tenha verificado pagamento. Não há callback financeiro nesta versão.
- A seleção atual e as revisões enviadas à cobrança são mantidas. Não há trilha completa de auditoria de todos os campos administrativos.
- Listagens carregam os dados do protótipo sem paginação; para volume institucional seriam necessárias paginação, otimização de consultas, gestão de segredos, limitação de tentativas de login e observabilidade.
- A validação de persistência foi local; configurar e validar Atlas e o serviço financeiro real depende dos respectivos ambientes.

## Autoria e colaboração

Projeto de Emanuel Phillipe, desenvolvido como atividade DIAW 03. Para contribuir, crie uma branch, mantenha modelos e README alinhados, execute os testes aplicáveis e descreva os cenários validados. Não há licença de distribuição definida no repositório; uma licença deve ser acordada pelo responsável antes de distribuição externa.

## Referências

- [Roteiro transcrito no repositório](docs/LAB03_Instrucoes_Desenvolvimento.md), conferido com o PDF do Laboratório 03 fornecido para esta implementação.
- [Template de README do professor](https://github.com/joaopauloaramuni/desenvolvimento-e-integracao-de-aplicacoes-web/blob/main/TEMPLATES/template_README.md), adaptado às tecnologias, modelos e evidências deste projeto.
- [Requisitos do Spring Boot 4.0](https://docs.spring.io/spring-boot/4.0/system-requirements.html).
- [Transações no Spring Data MongoDB](https://docs.spring.io/spring-data/mongodb/reference/mongodb/client-session-transactions.html).
- [PasswordEncoder no Spring Security](https://docs.spring.io/spring-security/reference/servlet/authentication/passwords/password-encoder.html).
- [React](https://react.dev/), [Vite](https://vite.dev/) e [Tailwind CSS](https://tailwindcss.com/).
