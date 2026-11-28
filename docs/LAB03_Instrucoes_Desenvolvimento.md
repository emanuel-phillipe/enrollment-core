## Sistema de Matrículas

Neste laboratório, vamos projetar um Sistema de Matrículas para uma Universidade. Leia atentamente a descrição fornecida pelo Product Owner e elabore o projeto detalhado do sistema.

## Stack Tecnológica:

- Linguagem: Java – JDK 25;

- Back-end: Spring Boot 4.0.x;

- Build e dependências: Apache Maven;

- Front-end: React + Vite;

- Banco de dados: MongoDB Atlas;

- Autenticação: login obrigatório (usuário e senha).

## Descrição do Sistema:

Uma universidade pretende informatizar seu sistema de matrículas. A secretaria da universidade gera o currículo para cada semestre e mantém as informações sobre as disciplinas, professores e alunos.

Cada curso tem um nome, um determinado número de créditos e é constituído por diversas disciplinas.

Os alunos podem se matricular em 4 disciplinas como 1ª opção (obrigatórias) e em mais 2 outras alternativas (optativas).

Há períodos para efetuar matrículas, durante os quais um aluno pode acessar o sistema para se matricular em disciplinas e/ou para cancelar matrículas feitas anteriormente.

Uma disciplina só fica ativa, isto é, só vai ocorrer no semestre seguinte se, no final do período de matrículas tiver, pelo menos, 3 alunos inscritos (matriculados). Caso contrário, a disciplina será cancelada. O número máximo de alunos inscritos a uma disciplina é de 60 e quando este número é atingido, as inscrições (matrículas) para essa disciplina são encerradas.

Após um aluno se inscrever para um semestre, o sistema de cobranças é notificado pelo sistema de matrículas, de modo que o aluno possa ser cobrado pelas disciplinas daquele semestre.

Os professores podem acessar o sistema para saber quais são os alunos que estão matriculados em cada disciplina.

Todos os usuários do sistema têm senhas que são utilizadas para validação do respectivo login.

## Processo de Desenvolvimento:

- Modelo de Análise: Diagrama de Caso de Uso referente ao sistema + Descrição em Histórias de Usuário em Markdown (.md), no README do Repositório, com URL enviado no Canvas;

- Projeto Estrutural: Diagrama de Classes referente ao sistema + Criação do projeto Spring Boot, contendo: classes, atributos e stub dos métodos modelados;

- Autenticação: implementação do login para todos os usuários do sistema (alunos, professores e secretaria), com validação de senha;

- Implementação do protótipo do sistema: principais funcionalidades usáveis, com interface em React + Vite e persistência no MongoDB Atlas;

- Correção dos diagramas: correção dos diagramas desenvolvidos ao longo do projeto, de acordo com feedback em aula.