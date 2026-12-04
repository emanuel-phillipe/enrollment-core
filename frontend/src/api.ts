export type Perfil = "ALUNO" | "PROFESSOR" | "ADMINISTRATIVO";
export type Usuario = {
  id: string;
  nome: string;
  sobrenome: string;
  email: string;
  cpf: string;
  telefone: string;
  unico: string;
  tipo: Perfil;
  status: "ATIVO" | "INATIVO";
};
export type Curso = {
  id: string;
  nome: string;
  creditos: number;
  turno: string;
  idDisciplinas: string[];
};
export type Disciplina = { id: string; nome: string };
export type Periodo = {
  id: string;
  nome: string;
  inicio: string;
  fim: string;
  status: "PLANEJADO" | "ABERTO" | "ENCERRADO";
};
export type OfertaView = {
  oferta: {
    id: string;
    cursoId: string;
    disciplinaId: string;
    professorId: string;
    periodoId: string;
    creditos: number;
    status: string;
  };
  disciplina: string;
  curso: string;
  professor: string;
  inscritos: number;
};
export type Matricula = {
  id: string;
  alunoId: string;
  periodoId: string;
  obrigatorias: string[];
  alternativas: string[];
  revisao: number;
  atualizadaEm: string;
};
export type Cobranca = {
  id: string;
  alunoId: string;
  periodoId: string;
  matriculaId: string;
  revisao: number;
  ofertas: string[];
  status: string;
  tentativas: number;
  criadoEm: string;
  erro?: string;
};
export type Painel = {
  usuario: Usuario;
  cursos: Curso[];
  disciplinas: Disciplina[];
  periodos: Periodo[];
  ofertas: OfertaView[];
  pessoas: Usuario[];
  alunos: { id: string; usuarioId: string; cursoId: string }[];
  matriculas: Matricula[];
  cobrancas: Cobranca[];
};
export type Inscrito = { matricula: string; nome: string; email: string };
let token = "";
export function setToken(value: string) {
  token = value;
}
export async function api<T>(
  path: string,
  method = "GET",
  body?: unknown,
): Promise<T> {
  const response = await fetch(
    `${import.meta.env.VITE_API_URL || "/api"}${path}`,
    {
      method,
      headers: {
        ...(body === undefined ? {} : { "Content-Type": "application/json" }),
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
      },
      body: body === undefined ? undefined : JSON.stringify(body),
    },
  ).catch(() => {
    throw new Error(
      "Não foi possível acessar a API. Verifique a conexão e se o servidor está em execução.",
    );
  });
  const text = await response.text();
  let result: { message?: string; fields?: string[] } = {};
  try {
    result = text ? JSON.parse(text) : {};
  } catch {
    /* An upstream proxy may return HTML. */
  }
  if (!response.ok) {
    if (response.status === 401 && path !== "/auth/login")
      window.dispatchEvent(new Event("session-expired"));
    throw new Error(
      result.fields?.length
        ? `${result.message} ${result.fields.join("; ")}`
        : result.message || `A operação falhou (${response.status}).`,
    );
  }
  return result as T;
}
