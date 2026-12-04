import { createFileRoute } from "@tanstack/react-router";
import { useCallback, useEffect, useRef, useState } from "react";
import type { FormEvent, ReactNode } from "react";
import { api, setToken } from "../api";
import type { Painel, Usuario, Periodo, OfertaView, Inscrito } from "../api";
export const Route = createFileRoute("/")({ component: App });
const date = (value: string) =>
  new Date(value).toLocaleString("pt-BR", {
    dateStyle: "short",
    timeStyle: "short",
  });
const labels: Record<string, string> = {
  ALUNO: "Aluno",
  PROFESSOR: "Professor",
  ADMINISTRATIVO: "Secretaria",
  ATIVO: "Ativo",
  INATIVO: "Inativo",
  PLANEJADO: "Planejado",
  ABERTO: "Aberto",
  ENCERRADO: "Encerrado",
  INSCRICOES_ABERTAS: "Em inscrição",
  ATIVA: "Confirmada",
  CANCELADA: "Cancelada",
  ENVIADO: "Enviada",
  PENDENTE: "Pendente",
};
function Icon({
  name = "book",
  className = "",
}: {
  name?: string;
  className?: string;
}) {
  const paths: Record<string, string> = {
    book: "M4 5h6l2 2 2-2h6v14h-6l-2 2-2-2H4V5Zm8 2v14",
    grid: "M3 3h7v7H3z M14 3h7v7h-7z M3 14h7v7H3z M14 14h7v7h-7z",
    people:
      "M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2 M9 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8 M22 21v-2a4 4 0 0 0-3-3.87 M16 3a4 4 0 0 1 0 8",
    calendar: "M4 5h16v16H4z M8 3v4 M16 3v4 M4 11h16 M8 15h2 M14 15h2",
    check: "m5 12 4 4L19 6",
    plus: "M12 5v14 M5 12h14",
    logout: "M9 21H3V3h6 M15 7l5 5-5 5 M7 12h13",
    money: "M3 5h18v14H3z M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8",
    search: "M21 21l-5-5 M10 18a8 8 0 1 0 0-16 8 8 0 0 0 0 16",
    close: "M6 6l12 12 M18 6 6 18",
  };
  return (
    <svg
      aria-hidden="true"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.7"
      strokeLinecap="round"
      strokeLinejoin="round"
      className={`h-5 w-5 shrink-0 ${className}`}
    >
      <path d={paths[name] || paths.book} />
    </svg>
  );
}
function Button({
  children,
  onClick,
  secondary = false,
  disabled = false,
  type = "button",
}: {
  children: ReactNode;
  onClick?: () => void;
  secondary?: boolean;
  disabled?: boolean;
  type?: "button" | "submit";
}) {
  return (
    <button
      type={type}
      onClick={onClick}
      disabled={disabled}
      className={`inline-flex min-h-11 items-center justify-center gap-2 rounded-lg px-4 py-2.5 text-sm font-semibold ${secondary ? "border border-slate-200 bg-white text-slate-700 hover:bg-slate-50" : "bg-blue-700 text-white shadow-sm hover:bg-blue-800"}`}
    >
      {children}
    </button>
  );
}
function Badge({ value }: { value: string }) {
  return (
    <span
      className={`inline-flex rounded-md px-2.5 py-1 text-xs font-semibold ${["ATIVO", "ATIVA", "ABERTO", "ENVIADO"].includes(value) ? "bg-emerald-50 text-emerald-800" : ["CANCELADA", "INATIVO"].includes(value) ? "bg-red-50 text-red-800" : "bg-slate-100 text-slate-600"}`}
    >
      {labels[value] || value}
    </span>
  );
}
function Empty({ text }: { text: string }) {
  return (
    <div className="rounded-xl border border-dashed border-slate-300 bg-white p-10 text-center text-slate-500">
      <Icon className="mx-auto mb-3 h-8 w-8 text-slate-400" />
      {text}
    </div>
  );
}
function Brand() {
  return (
    <div className="flex items-center gap-3">
      <span className="rounded-xl bg-blue-600 p-2.5 text-white">
        <Icon />
      </span>
      <div className="text-lg font-bold tracking-tight">
        Enrollment<span className="text-blue-400">Core</span>
        <div className="text-xs font-normal tracking-wide text-slate-400">
          GESTÃO ACADÊMICA
        </div>
      </div>
    </div>
  );
}
type Field = {
  name: string;
  label: string;
  type?: string;
  options?: { value: string; label: string }[];
  value?: string | number;
  min?: number;
  max?: number;
  pattern?: string;
  optional?: boolean;
};
type FormSpec = {
  title: string;
  description?: string;
  fields: Field[];
  submit: (values: Record<string, string>) => Promise<void>;
};
function FormModal({
  spec,
  close,
  busy,
  run,
  error,
}: {
  spec: FormSpec;
  close: () => void;
  busy: boolean;
  run: (fn: () => Promise<void>) => Promise<void>;
  error?: string;
}) {
  const ref = useRef<HTMLDialogElement>(null);
  useEffect(() => {
    const dialog = ref.current!;
    dialog.showModal();
    return () => dialog.close();
  }, []);
  return (
    <dialog
      ref={ref}
      aria-labelledby="form-title"
      onCancel={(e) => {
        if (busy) e.preventDefault();
        else close();
      }}
      className="fixed inset-0 m-auto max-h-[90dvh] w-[min(94vw,540px)] overflow-y-auto rounded-2xl p-6 shadow-2xl backdrop:bg-slate-950/50"
    >
      <div className="mb-5 flex items-start justify-between gap-4">
        <div>
          <h2 id="form-title" className="text-xl font-bold">
            {spec.title}
          </h2>
          {spec.description && (
            <p className="mt-2 text-sm text-slate-500">{spec.description}</p>
          )}
        </div>
        <button
          aria-label="Fechar formulário"
          disabled={busy}
          onClick={close}
          className="rounded-lg p-2 hover:bg-slate-100"
        >
          <Icon name="close" />
        </button>
      </div>
      <>
        {error && (
          <p
            role="alert"
            className="mb-4 rounded-lg bg-red-50 p-3 text-sm text-red-800"
          >
            {error}
          </p>
        )}
      </>
      <form
        onSubmit={(e) => {
          e.preventDefault();
          const values = Object.fromEntries(
            new FormData(e.currentTarget),
          ) as Record<string, string>;
          void run(async () => {
            await spec.submit(values);
            close();
          });
        }}
      >
        <fieldset disabled={busy} className="space-y-4">
          {spec.fields.map((f) => (
            <label key={f.name}>
              {f.label}
              {f.options ? (
                <select
                  name={f.name}
                  defaultValue={f.value ?? ""}
                  required={!f.optional}
                >
                  <option value="">Selecione</option>
                  {f.options.map((o) => (
                    <option key={o.value} value={o.value}>
                      {o.label}
                    </option>
                  ))}
                </select>
              ) : (
                <input
                  name={f.name}
                  type={f.type || "text"}
                  defaultValue={f.value ?? ""}
                  required={!f.optional}
                  min={f.min}
                  max={f.max}
                  minLength={f.type === "password" ? 8 : undefined}
                  maxLength={f.type === "password" ? 72 : undefined}
                  pattern={f.pattern}
                  autoComplete={f.type === "password" ? "new-password" : "off"}
                />
              )}
            </label>
          ))}
          <div className="flex justify-end gap-2 pt-3">
            <Button secondary onClick={close}>
              Cancelar
            </Button>
            <Button type="submit" disabled={busy}>
              {busy ? "Salvando…" : "Salvar"}
            </Button>
          </div>
        </fieldset>
      </form>
    </dialog>
  );
}
function Login({ onLogin }: { onLogin: (u: Usuario) => void }) {
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  async function submit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const form = new FormData(e.currentTarget);
    setBusy(true);
    setError("");
    try {
      const result = await api<{ token: string; usuario: Usuario }>(
        "/auth/login",
        "POST",
        { login: form.get("login"), senha: form.get("senha") },
      );
      setToken(result.token);
      onLogin(result.usuario);
    } catch (e) {
      setError((e as Error).message);
    } finally {
      setBusy(false);
    }
  }
  return (
    <div className="grid min-h-dvh lg:grid-cols-2">
      <aside className="relative flex flex-col justify-between overflow-hidden bg-[#102440] p-8 text-white sm:p-14">
        <Brand />
        <div className="relative z-10 my-16 max-w-lg">
          <span className="mb-6 inline-block rounded-full border border-blue-400/30 bg-blue-400/10 px-4 py-2 text-sm text-blue-200">
            Seu próximo semestre começa aqui
          </span>
          <h1 className="text-4xl leading-tight font-semibold sm:text-5xl">
            Mais conhecimento.
            <br />
            <span className="text-blue-300">Novas possibilidades.</span>
          </h1>
          <p className="mt-6 max-w-sm text-lg leading-relaxed text-slate-300">
            Organize suas disciplinas e acompanhe sua jornada acadêmica em um só
            lugar.
          </p>
          <div className="mt-10 flex gap-8 text-sm text-slate-300">
            <span className="flex items-center gap-2">
              <Icon name="check" className="text-blue-300" />
              Matrícula online
            </span>
            <span className="flex items-center gap-2">
              <Icon name="check" className="text-blue-300" />
              Acesso seguro
            </span>
          </div>
        </div>
        <p className="text-sm text-slate-400">
          Portal acadêmico · Sistema de Matrículas
        </p>
        <div className="pointer-events-none absolute -right-32 -bottom-32 h-96 w-96 rounded-full border-[60px] border-blue-400/10" />
      </aside>
      <main className="flex items-center justify-center bg-white p-7 sm:p-14">
        <div className="w-full max-w-sm">
          <div className="mb-8 inline-flex rounded-xl bg-blue-50 p-3 text-blue-700">
            <Icon name="people" className="h-7 w-7" />
          </div>
          <h2 className="text-3xl font-bold tracking-tight">
            Boas-vindas ao portal
          </h2>
          <p className="mt-3 mb-8 text-slate-500">
            Entre com seus dados de acesso institucionais.
          </p>
          {error && (
            <p
              role="alert"
              className="mb-5 rounded-lg bg-red-50 p-3 text-sm text-red-800"
            >
              {error}
            </p>
          )}
          <form onSubmit={submit} className="space-y-5">
            <label>
              E-mail ou identificador
              <input
                name="login"
                autoComplete="username"
                required
                placeholder="seu.email@universidade.local"
              />
            </label>
            <label>
              Senha
              <input
                name="senha"
                type="password"
                autoComplete="current-password"
                required
                placeholder="Digite sua senha"
              />
            </label>
            <div className="pt-2">
              <button
                disabled={busy}
                className="min-h-12 w-full rounded-lg bg-blue-700 px-4 py-3 font-semibold text-white hover:bg-blue-800"
              >
                {busy ? "Entrando…" : "Acessar portal"}
              </button>
            </div>
          </form>
          <p className="mt-8 border-t border-slate-100 pt-6 text-sm leading-relaxed text-slate-500">
            Primeiro acesso ou problema com a senha? Procure a secretaria
            acadêmica da sua instituição.
          </p>
        </div>
      </main>
    </div>
  );
}
function App() {
  const [user, setUser] = useState<Usuario | null>(null);
  const [data, setData] = useState<Painel | null>(null);
  const [tab, setTab] = useState("inicio");
  const [periodId, setPeriodId] = useState("");
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState<{
    text: string;
    error: boolean;
  } | null>(null);
  const [form, setForm] = useState<FormSpec | null>(null);
  const [search, setSearch] = useState("");
  const [required, setRequired] = useState<string[]>([]);
  const [alternatives, setAlternatives] = useState<string[]>([]);
  const [roster, setRoster] = useState<{
    title: string;
    alunos: Inscrito[];
  } | null>(null);
  const clear = useCallback(() => {
    setToken("");
    setUser(null);
    setData(null);
    setPeriodId("");
    setTab("inicio");
    setForm(null);
    setRoster(null);
    setMessage(null);
    setSearch("");
  }, []);
  useEffect(() => {
    const expired = () => {
      clear();
    };
    window.addEventListener("session-expired", expired);
    return () => window.removeEventListener("session-expired", expired);
  }, [clear]);
  const refresh = useCallback(async () => {
    const value = await api<Painel>("/painel");
    setData(value);
    setUser(value.usuario);
    setPeriodId((current) =>
      value.periodos.some((p) => p.id === current)
        ? current
        : [...value.periodos]
            .sort((a, b) => b.inicio.localeCompare(a.inicio))
            .find((p) => p.status === "ABERTO")?.id ||
          value.periodos[0]?.id ||
          "",
    );
  }, []);
  useEffect(() => {
    if (user?.id)
      void refresh().catch((e) => setMessage({ text: e.message, error: true }));
  }, [user?.id, refresh]);
  const current = data?.matriculas.find((m) => m.periodoId === periodId);
  useEffect(() => {
    setRequired(current?.obrigatorias || []);
    setAlternatives(current?.alternativas || []);
  }, [current, periodId]);
  async function run(fn: () => Promise<void>) {
    setBusy(true);
    setMessage(null);
    try {
      await fn();
      await refresh();
      setMessage({ text: "Operação realizada com sucesso.", error: false });
    } catch (e) {
      setMessage({ text: (e as Error).message, error: true });
    } finally {
      setBusy(false);
    }
  }
  if (!user)
    return (
      <Login
        onLogin={(u) => {
          setMessage(null);
          setUser(u);
        }}
      />
    );
  const admin = user.tipo === "ADMINISTRATIVO";
  const student = user.tipo === "ALUNO";
  const period = data?.periodos.find((p) => p.id === periodId);
  const offers =
    data?.ofertas.filter((o) => o.oferta.periodoId === periodId) || [];
  const filtered = offers.filter((o) =>
    `${o.disciplina} ${o.professor} ${o.curso}`
      .toLowerCase()
      .includes(search.toLowerCase()),
  );
  const canEnroll =
    period?.status === "ABERTO" &&
    Date.now() >= Date.parse(period.inicio) &&
    Date.now() < Date.parse(period.fim);
  const nav = admin
    ? [
        ["inicio", "Visão geral", "grid"],
        ["pessoas", "Pessoas", "people"],
        ["cursos", "Cursos", "book"],
        ["disciplinas", "Disciplinas", "book"],
        ["periodos", "Currículo e períodos", "calendar"],
        ["cobrancas", "Cobranças", "money"],
      ]
    : student
      ? [
          ["inicio", "Minhas matrículas", "grid"],
          ["historico", "Histórico e cobranças", "calendar"],
        ]
      : [["inicio", "Minhas turmas", "book"]];
  const options = (values: { id: string; nome: string }[]) =>
    values.map((v) => ({ value: v.id, label: v.nome }));
  function pessoaForm(person?: Usuario) {
    if (!data) return;
    const fields: Field[] = [
      { name: "nome", label: "Nome", value: person?.nome },
      { name: "sobrenome", label: "Sobrenome", value: person?.sobrenome },
      { name: "email", label: "E-mail", type: "email", value: person?.email },
      {
        name: "cpf",
        label: "CPF (11 dígitos)",
        pattern: "[0-9]{11}",
        value: person?.cpf,
      },
      {
        name: "telefone",
        label: "Telefone",
        optional: true,
        value: person?.telefone,
      },
      {
        name: "senha",
        label: person
          ? "Nova senha (mínimo 8 caracteres)"
          : "Senha inicial (mínimo 8 caracteres)",
        type: "password",
      },
      {
        name: "tipo",
        label: "Perfil (preservado na edição)",
        value: person?.tipo,
        options: Object.entries(labels)
          .filter(([k]) => ["ALUNO", "PROFESSOR", "ADMINISTRATIVO"].includes(k))
          .map(([value, label]) => ({ value, label })),
      },
      {
        name: "cursoId",
        label: "Curso (obrigatório para aluno)",
        optional: true,
        value: data.alunos.find((a) => a.usuarioId === person?.id)?.cursoId,
        options: options(data.cursos),
      },
    ];
    setForm({
      title: person ? "Editar pessoa" : "Cadastrar pessoa",
      description: person
        ? "A edição redefine a senha. O perfil não pode ser alterado."
        : "O identificador institucional será gerado automaticamente.",
      fields,
      submit: async (values) => {
        await api(
          `/admin/usuarios${person ? `/${person.id}` : ""}`,
          person ? "PUT" : "POST",
          values,
        );
      },
    });
  }
  function cursoForm(id?: string) {
    const c = data?.cursos.find((c) => c.id === id);
    setForm({
      title: id ? "Editar curso" : "Novo curso",
      fields: [
        { name: "nome", label: "Nome do curso", value: c?.nome },
        {
          name: "creditos",
          label: "Créditos totais",
          type: "number",
          min: 1,
          value: c?.creditos,
        },
        {
          name: "turno",
          label: "Turno",
          value: c?.turno,
          options: [
            { value: "MANHA", label: "Manhã" },
            { value: "TARDE", label: "Tarde" },
            { value: "NOITE", label: "Noite" },
          ],
        },
      ],
      submit: async (v) => {
        await api(`/admin/cursos${id ? `/${id}` : ""}`, id ? "PUT" : "POST", {
          ...v,
          creditos: Number(v.creditos),
        });
      },
    });
  }
  function disciplinaForm(id?: string) {
    setForm({
      title: id ? "Editar disciplina" : "Nova disciplina",
      fields: [
        {
          name: "nome",
          label: "Nome da disciplina",
          value: data?.disciplinas.find((d) => d.id === id)?.nome,
        },
      ],
      submit: async (v) => {
        await api(
          `/admin/disciplinas${id ? `/${id}` : ""}`,
          id ? "PUT" : "POST",
          v,
        );
      },
    });
  }
  function periodoForm() {
    setForm({
      title: "Novo período",
      description:
        "Crie o período, monte o currículo e então abra as inscrições.",
      fields: [
        { name: "nome", label: "Semestre (ex.: 2027.1)" },
        {
          name: "inicio",
          label: "Início das matrículas (horário local)",
          type: "datetime-local",
        },
        {
          name: "fim",
          label: "Fim das matrículas (horário local)",
          type: "datetime-local",
        },
      ],
      submit: async (v) => {
        const p = await api<Periodo>("/admin/periodos", "POST", {
          ...v,
          inicio: new Date(v.inicio).toISOString(),
          fim: new Date(v.fim).toISOString(),
        });
        setPeriodId(p.id);
      },
    });
  }
  function ofertaForm() {
    if (!data) return;
    setForm({
      title: "Adicionar ao currículo",
      fields: [
        { name: "cursoId", label: "Curso", options: options(data.cursos) },
        {
          name: "disciplinaId",
          label: "Disciplina",
          options: options(data.disciplinas),
        },
        {
          name: "professorId",
          label: "Professor",
          options: options(
            data.pessoas
              .filter((p) => p.tipo === "PROFESSOR" && p.status === "ATIVO")
              .map((p) => ({ ...p, nome: `${p.nome} ${p.sobrenome}` })),
          ),
        },
        {
          name: "creditos",
          label: "Créditos da disciplina",
          type: "number",
          min: 1,
          value: 4,
        },
      ],
      submit: async (v) => {
        await api(`/admin/periodos/${periodId}/ofertas`, "POST", {
          ...v,
          creditos: Number(v.creditos),
        });
      },
    });
  }
  function choose(id: string, kind: "obrigatoria" | "alternativa") {
    if (kind === "obrigatoria") {
      if (required.includes(id)) setRequired(required.filter((v) => v !== id));
      else if (required.length < 4) {
        setRequired([...required, id]);
        setAlternatives(alternatives.filter((v) => v !== id));
      } else
        setMessage({
          text: "Você já selecionou 4 disciplinas obrigatórias.",
          error: true,
        });
    } else {
      if (alternatives.includes(id))
        setAlternatives(alternatives.filter((v) => v !== id));
      else if (alternatives.length < 2) {
        setAlternatives([...alternatives, id]);
        setRequired(required.filter((v) => v !== id));
      } else
        setMessage({
          text: "Você já selecionou 2 disciplinas alternativas.",
          error: true,
        });
    }
  }
  const title = nav.find((n) => n[0] === tab)?.[1] || "Portal acadêmico";
  const dirty =
    JSON.stringify(required) !== JSON.stringify(current?.obrigatorias || []) ||
    JSON.stringify(alternatives) !==
      JSON.stringify(current?.alternativas || []);
  return (
    <div className="min-h-dvh lg:flex">
      <aside className="flex shrink-0 flex-col bg-[#102440] px-5 py-6 text-white lg:fixed lg:inset-y-0 lg:w-64">
        <Brand />
        <p className="mt-10 mb-3 hidden px-3 text-xs font-semibold tracking-widest text-slate-400 lg:block">
          PORTAL ACADÊMICO
        </p>
        <nav
          aria-label="Navegação principal"
          className="mt-5 flex gap-2 overflow-x-auto lg:mt-0 lg:flex-col"
        >
          {nav.map(([key, label, icon]) => (
            <button
              key={key}
              onClick={() => {
                setTab(key);
                setSearch("");
                setRoster(null);
              }}
              aria-current={tab === key ? "page" : undefined}
              className={`flex items-center gap-3 whitespace-nowrap rounded-lg px-3 py-3 text-sm ${tab === key ? "bg-blue-600 font-semibold text-white" : "text-slate-300 hover:bg-white/5"}`}
            >
              <Icon name={icon} />
              {label}
            </button>
          ))}
        </nav>
        <div className="mt-auto hidden border-t border-white/10 pt-5 lg:block">
          <p className="text-sm text-slate-300">
            Uma jornada, muitas possibilidades.
          </p>
          <p className="mt-2 text-xs text-slate-500">EnrollmentCore · LAB 03</p>
        </div>
      </aside>
      <div className="min-w-0 flex-1 lg:ml-64">
        <header className="flex min-h-20 items-center justify-between gap-4 border-b border-slate-200 bg-white px-5 lg:px-9">
          <div className="text-sm text-slate-500">
            Portal <span className="mx-2 text-slate-300">/</span>
            <span className="text-slate-800">{title}</span>
          </div>
          <div className="flex items-center gap-3">
            <div className="hidden text-right sm:block">
              <p className="text-sm font-semibold">
                {user.nome} {user.sobrenome}
              </p>
              <p className="text-xs text-slate-500">
                {labels[user.tipo]} · {user.unico}
              </p>
            </div>
            <span className="flex h-10 w-10 items-center justify-center rounded-full bg-blue-100 text-sm font-bold text-blue-800">
              {user.nome[0]}
              {user.sobrenome[0]}
            </span>
            <button
              title="Sair"
              aria-label="Sair do portal"
              disabled={busy}
              onClick={() => {
                (async () => {
                  setBusy(true);
                  try {
                    await api("/auth/logout", "POST");
                    clear();
                  } catch (e) {
                    setMessage({ text: (e as Error).message, error: true });
                  } finally {
                    setBusy(false);
                  }
                })();
              }}
              className="rounded-lg p-2 text-slate-400 hover:bg-slate-100 hover:text-slate-700"
            >
              <Icon name="logout" />
            </button>
          </div>
        </header>
        <main className="mx-auto max-w-[1500px] p-5 pb-28 lg:p-9">
          <div className="mb-7 flex flex-wrap items-end justify-between gap-5">
            <div>
              <p className="mb-2 text-sm text-slate-500">
                {student
                  ? "Planeje seu próximo passo"
                  : admin
                    ? "Secretaria acadêmica"
                    : "Espaço do professor"}
              </p>
              <h1 className="text-3xl font-bold tracking-tight">{title}</h1>
              <p className="mt-2 text-sm text-slate-500">
                {student
                  ? "Escolha suas disciplinas e acompanhe sua matrícula."
                  : admin
                    ? "Organize a oferta acadêmica e acompanhe as inscrições."
                    : "Acompanhe as disciplinas e os alunos das suas turmas."}
              </p>
            </div>
            <div className="flex items-center gap-3">
              <Button
                secondary
                disabled={busy}
                onClick={() => {
                  void run(async () => {});
                }}
              >
                Atualizar
              </Button>
              {["inicio", "periodos"].includes(tab) && (
                <label className="min-w-36 text-xs text-slate-500">
                  Semestre
                  <select
                    aria-label="Semestre"
                    value={periodId}
                    disabled={busy}
                    onChange={(e) => {
                      if (
                        !student ||
                        !dirty ||
                        window.confirm(
                          "Descartar as escolhas ainda não salvas?",
                        )
                      ) {
                        setPeriodId(e.target.value);
                        setRoster(null);
                      }
                    }}
                    className="mt-1 py-2 text-sm"
                  >
                    {!data?.periodos.length && (
                      <option value="">Nenhum período</option>
                    )}
                    {data?.periodos.map((p) => (
                      <option key={p.id} value={p.id}>
                        {p.nome}
                      </option>
                    ))}
                  </select>
                </label>
              )}
            </div>
          </div>
          {message && (
            <div
              role={message.error ? "alert" : "status"}
              className={`mb-6 flex items-center justify-between gap-3 rounded-lg border p-4 text-sm ${message.error ? "border-red-200 bg-red-50 text-red-800" : "border-emerald-200 bg-emerald-50 text-emerald-800"}`}
            >
              {message.text}
              <button
                onClick={() => setMessage(null)}
                aria-label="Fechar aviso"
              >
                <Icon name="close" />
              </button>
            </div>
          )}
          {!data ? (
            <Empty text="Carregando dados da API… Se a conexão falhar, use Atualizar." />
          ) : (
            <>
              {tab === "inicio" && (
                <>
                  <div className="mb-7 grid gap-4 sm:grid-cols-3">
                    {(student
                      ? [
                          [
                            "Obrigatórias selecionadas",
                            `${required.length} / 4`,
                            "book",
                          ],
                          [
                            "Alternativas selecionadas",
                            `${alternatives.length} / 2`,
                            "calendar",
                          ],
                          [
                            "Créditos selecionados",
                            String(
                              offers
                                .filter((o) => required.includes(o.oferta.id))
                                .reduce((sum, o) => sum + o.oferta.creditos, 0),
                            ),
                            "check",
                          ],
                        ]
                      : admin
                        ? [
                            [
                              "Disciplinas ofertadas",
                              String(offers.length),
                              "book",
                            ],
                            [
                              "Inscrições no semestre",
                              String(
                                offers.reduce((s, o) => s + o.inscritos, 0),
                              ),
                              "people",
                            ],
                            [
                              "Pessoas cadastradas",
                              String(data.pessoas.length),
                              "grid",
                            ],
                          ]
                        : [
                            [
                              "Minhas disciplinas",
                              String(offers.length),
                              "book",
                            ],
                            [
                              "Alunos por inscrição",
                              String(
                                offers.reduce((s, o) => s + o.inscritos, 0),
                              ),
                              "people",
                            ],
                            [
                              "Turmas confirmadas",
                              String(
                                offers.filter(
                                  (o) => o.oferta.status === "ATIVA",
                                ).length,
                              ),
                              "check",
                            ],
                          ]
                    ).map(([label, value, icon]) => (
                      <div
                        key={label}
                        className="flex items-start justify-between rounded-xl border border-slate-200 bg-white p-5"
                      >
                        <div>
                          <p className="text-sm text-slate-500">{label}</p>
                          <p className="mt-3 text-3xl font-semibold tracking-tight">
                            {value}
                          </p>
                        </div>
                        <span className="rounded-lg bg-blue-50 p-3 text-blue-700">
                          <Icon name={icon} />
                        </span>
                      </div>
                    ))}
                  </div>
                  {period && (
                    <div className="mb-7 flex flex-wrap items-center justify-between gap-4 rounded-xl border border-blue-100 bg-blue-50/70 p-5">
                      <div className="flex items-start gap-3">
                        <Icon name="calendar" className="mt-1 text-blue-700" />
                        <div>
                          <p className="font-semibold">
                            Matrículas · {period.nome}
                          </p>
                          <p className="mt-1 text-sm text-slate-600">
                            {date(period.inicio)} até {date(period.fim)}
                          </p>
                          {student && (
                            <p className="mt-2 text-sm text-slate-500">
                              Alternativas são opções de reserva e não geram
                              cobrança.
                            </p>
                          )}
                        </div>
                      </div>
                      <Badge
                        value={
                          canEnroll
                            ? "ABERTO"
                            : period.status === "ABERTO"
                              ? "Fora do prazo"
                              : period.status
                        }
                      />
                    </div>
                  )}
                  {admin ? (
                    <div className="grid gap-6 md:grid-cols-2">
                      <section className="rounded-xl border border-slate-200 bg-white p-6">
                        <h2 className="text-lg font-semibold">
                          Preparar o próximo semestre
                        </h2>
                        <p className="mt-2 mb-5 text-sm leading-relaxed text-slate-500">
                          Cadastre pessoas e disciplinas, monte o currículo e
                          abra o período para receber matrículas.
                        </p>
                        <Button onClick={() => setTab("periodos")}>
                          Gerenciar currículo
                        </Button>
                      </section>
                      <section className="rounded-xl border border-slate-200 bg-white p-6">
                        <h2 className="text-lg font-semibold">
                          Integração de cobranças
                        </h2>
                        <p className="mt-2 mb-5 text-sm text-slate-500">
                          {
                            data.cobrancas.filter(
                              (e) => e.status === "PENDENTE",
                            ).length
                          }{" "}
                          notificações aguardam entrega. A matrícula permanece
                          salva mesmo se o serviço de cobrança estiver
                          indisponível.
                        </p>
                        <Button secondary onClick={() => setTab("cobrancas")}>
                          Acompanhar entregas
                        </Button>
                      </section>
                      <section className="md:col-span-2">
                        <h2 className="mb-4 text-lg font-semibold">
                          Oferta do semestre
                        </h2>
                        {offers.length ? (
                          <OfferTable offers={offers} />
                        ) : (
                          <Empty text="Nenhuma disciplina ofertada neste semestre." />
                        )}
                      </section>
                    </div>
                  ) : (
                    <>
                      <div className="mb-5 flex flex-wrap items-center justify-between gap-4">
                        <h2 className="text-lg font-semibold">
                          {student
                            ? "Disciplinas disponíveis"
                            : "Turmas atribuídas"}{" "}
                          <span className="ml-2 text-sm font-normal text-slate-400">
                            {offers.length} disciplinas
                          </span>
                        </h2>
                        <div className="relative w-full sm:w-72">
                          <Icon
                            name="search"
                            className="absolute top-3.5 left-3 text-slate-400"
                          />
                          <input
                            aria-label="Buscar disciplina"
                            value={search}
                            onChange={(e) => setSearch(e.target.value)}
                            placeholder="Buscar disciplina ou professor"
                            className="pl-10 text-sm"
                          />
                        </div>
                      </div>
                      <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
                        {filtered.map((o) => (
                          <article
                            key={o.oferta.id}
                            className={`flex flex-col rounded-xl border bg-white p-5 ${required.includes(o.oferta.id) && student ? "border-blue-400 ring-1 ring-blue-100" : "border-slate-200"}`}
                          >
                            <div className="mb-5 flex items-center justify-between">
                              <span className="rounded-lg bg-slate-50 p-2.5 text-blue-700">
                                <Icon />
                              </span>
                              <Badge value={o.oferta.status} />
                            </div>
                            <h3 className="text-lg font-semibold">
                              {o.disciplina}
                            </h3>
                            <p className="mt-1 text-sm text-slate-500">
                              {o.curso}
                            </p>
                            <p className="mt-4 flex items-center gap-2 text-sm text-slate-500">
                              <Icon name="people" className="h-4 w-4" />
                              {o.professor}
                            </p>
                            <div className="mt-5 flex justify-between text-sm">
                              <span className="text-slate-500">
                                {o.oferta.creditos} créditos
                              </span>
                              <span
                                className={
                                  o.inscritos >= 60
                                    ? "font-semibold text-red-700"
                                    : "text-slate-600"
                                }
                              >
                                {o.inscritos} / 60 alunos
                              </span>
                            </div>
                            <div className="mt-2 mb-5 h-1.5 overflow-hidden rounded-full bg-slate-100">
                              <div
                                className="h-full rounded-full bg-blue-500"
                                style={{
                                  width: `${(o.inscritos / 60) * 100}%`,
                                }}
                              />
                            </div>
                            <div className="mt-auto">
                              {student ? (
                                <div className="flex gap-2">
                                  <button
                                    disabled={
                                      busy ||
                                      !canEnroll ||
                                      (o.inscritos >= 60 &&
                                        !required.includes(o.oferta.id)) ||
                                      o.oferta.status !== "INSCRICOES_ABERTAS"
                                    }
                                    onClick={() =>
                                      choose(o.oferta.id, "obrigatoria")
                                    }
                                    aria-pressed={required.includes(
                                      o.oferta.id,
                                    )}
                                    className={`min-h-11 flex-1 rounded-lg border px-2 py-2 text-sm font-semibold ${required.includes(o.oferta.id) ? "border-blue-700 bg-blue-700 text-white" : "border-slate-200 text-slate-600 hover:bg-slate-50"}`}
                                  >
                                    {required.includes(o.oferta.id)
                                      ? "✓ Obrigatória"
                                      : "Obrigatória"}
                                  </button>
                                  <button
                                    disabled={
                                      busy ||
                                      !canEnroll ||
                                      o.oferta.status !== "INSCRICOES_ABERTAS"
                                    }
                                    onClick={() =>
                                      choose(o.oferta.id, "alternativa")
                                    }
                                    aria-pressed={alternatives.includes(
                                      o.oferta.id,
                                    )}
                                    className={`min-h-11 flex-1 rounded-lg border px-2 py-2 text-sm font-semibold ${alternatives.includes(o.oferta.id) ? "border-teal-600 bg-teal-50 text-teal-800" : "border-slate-200 text-slate-600 hover:bg-slate-50"}`}
                                  >
                                    {alternatives.includes(o.oferta.id)
                                      ? "✓ Alternativa"
                                      : "Alternativa"}
                                  </button>
                                </div>
                              ) : (
                                <Button
                                  secondary
                                  disabled={busy}
                                  onClick={() => {
                                    void run(async () => {
                                      const alunos = await api<Inscrito[]>(
                                        `/professor/ofertas/${o.oferta.id}/alunos`,
                                      );
                                      setRoster({
                                        title: o.disciplina,
                                        alunos,
                                      });
                                    });
                                  }}
                                >
                                  Consultar alunos
                                </Button>
                              )}
                            </div>
                          </article>
                        ))}
                      </div>
                      {!filtered.length && (
                        <Empty text="Nenhuma disciplina encontrada para este semestre." />
                      )}
                      {student && (
                        <section className="mt-7 rounded-xl border border-slate-200 bg-white p-5">
                          <div className="flex flex-wrap items-center justify-between gap-4">
                            <div>
                              <h2 className="font-semibold">
                                Sua seleção para {period?.nome || "o semestre"}
                              </h2>
                              <p className="mt-1 text-sm text-slate-500">
                                {required.length} obrigatórias e{" "}
                                {alternatives.length} alternativas.{" "}
                                {dirty
                                  ? "Há escolhas ainda não salvas."
                                  : current
                                    ? "Sua seleção está salva."
                                    : "Selecione disciplinas para começar."}
                              </p>
                            </div>
                            <div className="flex flex-wrap gap-2">
                              <Button
                                secondary
                                disabled={
                                  busy ||
                                  !canEnroll ||
                                  !current ||
                                  !current.obrigatorias.length
                                }
                                onClick={() => {
                                  if (
                                    window.confirm(
                                      "Cancelar todas as matrículas deste semestre?",
                                    )
                                  )
                                    void run(async () => {
                                      await api(
                                        `/aluno/periodos/${periodId}/matricula`,
                                        "DELETE",
                                      );
                                    });
                                }}
                              >
                                Cancelar matrícula
                              </Button>
                              <Button
                                disabled={
                                  busy ||
                                  !canEnroll ||
                                  !dirty ||
                                  (required.length === 0 &&
                                    alternatives.length > 0)
                                }
                                onClick={() => {
                                  void run(async () => {
                                    await api(
                                      `/aluno/periodos/${periodId}/matricula`,
                                      "PUT",
                                      {
                                        obrigatorias: required,
                                        alternativas: alternatives,
                                      },
                                    );
                                  });
                                }}
                              >
                                {busy ? "Salvando…" : "Salvar matrícula"}
                              </Button>
                            </div>
                          </div>
                          <p className="mt-4 border-t border-slate-100 pt-3 text-xs leading-relaxed text-slate-500">
                            Até 4 obrigatórias e 2 alternativas. Turmas com
                            menos de 3 inscritos serão canceladas ao encerrar o
                            período. O limite é de 60 alunos por turma.
                          </p>
                        </section>
                      )}
                      {roster && (
                        <section className="mt-7 rounded-xl border border-slate-200 bg-white p-5">
                          <h2 className="mb-4 text-lg font-semibold">
                            Alunos · {roster.title}
                          </h2>
                          {roster.alunos.length ? (
                            <div className="overflow-auto">
                              <table className="w-full text-left text-sm">
                                <thead>
                                  <tr className="border-b border-slate-200 text-slate-500">
                                    <th className="p-3">Identificador</th>
                                    <th className="p-3">Aluno</th>
                                    <th className="p-3">E-mail</th>
                                  </tr>
                                </thead>
                                <tbody>
                                  {roster.alunos.map((a) => (
                                    <tr
                                      key={a.matricula}
                                      className="border-b border-slate-100"
                                    >
                                      <td className="p-3 font-mono">
                                        {a.matricula}
                                      </td>
                                      <td className="p-3">{a.nome}</td>
                                      <td className="p-3">{a.email}</td>
                                    </tr>
                                  ))}
                                </tbody>
                              </table>
                            </div>
                          ) : (
                            <Empty text="Ainda não há alunos matriculados nesta disciplina." />
                          )}
                        </section>
                      )}
                    </>
                  )}
                </>
              )}
              {tab === "pessoas" && (
                <>
                  <SectionHeader
                    title="Alunos, professores e secretaria"
                    action="Cadastrar pessoa"
                    onClick={() => pessoaForm()}
                  />
                  <input
                    aria-label="Buscar pessoa"
                    placeholder="Buscar por nome, e-mail ou identificador"
                    value={search}
                    onChange={(e) => setSearch(e.target.value)}
                    className="mb-5 max-w-lg text-sm"
                  />
                  <div className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
                    <table className="w-full text-left text-sm">
                      <thead className="bg-slate-50 text-slate-500">
                        <tr>
                          {[
                            "Pessoa",
                            "Identificador",
                            "Perfil",
                            "Status",
                            "Ações",
                          ].map((h) => (
                            <th key={h} className="p-4 font-medium">
                              {h}
                            </th>
                          ))}
                        </tr>
                      </thead>
                      <tbody>
                        {data.pessoas
                          .filter((p) =>
                            `${p.nome} ${p.sobrenome} ${p.email} ${p.unico}`
                              .toLowerCase()
                              .includes(search.toLowerCase()),
                          )
                          .map((p) => (
                            <tr
                              key={p.id}
                              className="border-t border-slate-100"
                            >
                              <td className="p-4">
                                <p className="font-semibold">
                                  {p.nome} {p.sobrenome}
                                </p>
                                <p className="mt-1 text-slate-500">{p.email}</p>
                              </td>
                              <td className="p-4 font-mono text-xs">
                                {p.unico}
                              </td>
                              <td className="p-4">{labels[p.tipo]}</td>
                              <td className="p-4">
                                <Badge value={p.status} />
                              </td>
                              <td className="p-4">
                                <div className="flex gap-2">
                                  <Button
                                    secondary
                                    disabled={busy}
                                    onClick={() => pessoaForm(p)}
                                  >
                                    Editar
                                  </Button>
                                  <Button
                                    secondary
                                    disabled={busy || p.id === user.id}
                                    onClick={() => {
                                      void run(async () => {
                                        await api(
                                          `/admin/usuarios/${p.id}/status`,
                                          "POST",
                                        );
                                      });
                                    }}
                                  >
                                    {p.status === "ATIVO"
                                      ? "Inativar"
                                      : "Ativar"}
                                  </Button>
                                </div>
                              </td>
                            </tr>
                          ))}
                      </tbody>
                    </table>
                  </div>
                </>
              )}
              {tab === "cursos" && (
                <>
                  <SectionHeader
                    title="Catálogo de cursos"
                    action="Novo curso"
                    onClick={() => cursoForm()}
                  />
                  <div className="grid gap-4 md:grid-cols-2">
                    {data.cursos.map((c) => (
                      <article
                        key={c.id}
                        className="rounded-xl border border-slate-200 bg-white p-6"
                      >
                        <Icon className="mb-4 text-blue-600" />
                        <h2 className="text-xl font-semibold">{c.nome}</h2>
                        <p className="mt-3 mb-5 text-sm text-slate-500">
                          {c.creditos} créditos ·{" "}
                          {
                            (
                              {
                                MANHA: "Manhã",
                                TARDE: "Tarde",
                                NOITE: "Noite",
                              } as Record<string, string>
                            )[c.turno]
                          }{" "}
                          · {c.idDisciplinas?.length || 0} disciplinas
                          vinculadas
                        </p>
                        <Button secondary onClick={() => cursoForm(c.id)}>
                          Editar curso
                        </Button>
                      </article>
                    ))}
                  </div>
                  {!data.cursos.length && (
                    <Empty text="Cadastre o primeiro curso da instituição." />
                  )}
                </>
              )}
              {tab === "disciplinas" && (
                <>
                  <SectionHeader
                    title="Catálogo de disciplinas"
                    action="Nova disciplina"
                    onClick={() => disciplinaForm()}
                  />
                  <div className="grid gap-4 md:grid-cols-2">
                    {data.disciplinas.map((d) => (
                      <article
                        key={d.id}
                        className="flex items-center justify-between gap-3 rounded-xl border border-slate-200 bg-white p-5"
                      >
                        <h2 className="font-semibold">{d.nome}</h2>
                        <Button secondary onClick={() => disciplinaForm(d.id)}>
                          Editar
                        </Button>
                      </article>
                    ))}
                  </div>
                  {!data.disciplinas.length && (
                    <Empty text="Cadastre disciplinas para montar o currículo." />
                  )}
                </>
              )}
              {tab === "periodos" && (
                <>
                  <SectionHeader
                    title="Planejamento semestral"
                    action="Novo período"
                    onClick={periodoForm}
                  />
                  {period ? (
                    <>
                      <section className="mb-6 rounded-xl border border-slate-200 bg-white p-6">
                        <div className="flex flex-wrap items-start justify-between gap-4">
                          <div>
                            <div className="flex items-center gap-3">
                              <h2 className="text-xl font-semibold">
                                Semestre {period.nome}
                              </h2>
                              <Badge value={period.status} />
                            </div>
                            <p className="mt-3 text-sm text-slate-500">
                              Inscrições: {date(period.inicio)} a{" "}
                              {date(period.fim)}
                            </p>
                            <p className="mt-2 max-w-2xl text-sm text-slate-500">
                              O currículo pode ser alterado durante o
                              planejamento. Ao encerrar, turmas com menos de 3
                              alunos são canceladas e as cobranças são
                              atualizadas.
                            </p>
                          </div>
                          <div className="flex flex-wrap gap-2">
                            {period.status === "PLANEJADO" && (
                              <>
                                <Button
                                  secondary
                                  disabled={busy}
                                  onClick={ofertaForm}
                                >
                                  <Icon name="plus" />
                                  Adicionar disciplina
                                </Button>
                                <Button
                                  disabled={busy || !offers.length}
                                  onClick={() => {
                                    void run(async () => {
                                      await api(
                                        `/admin/periodos/${period.id}/abrir`,
                                        "POST",
                                      );
                                    });
                                  }}
                                >
                                  Abrir inscrições
                                </Button>
                              </>
                            )}
                            {period.status === "ABERTO" && (
                              <Button
                                disabled={busy}
                                onClick={() => {
                                  if (
                                    window.confirm(
                                      "Encerrar o período agora? Turmas com menos de 3 alunos serão canceladas. Esta ação não pode ser desfeita.",
                                    )
                                  )
                                    void run(async () => {
                                      await api(
                                        `/admin/periodos/${period.id}/encerrar`,
                                        "POST",
                                      );
                                    });
                                }}
                              >
                                Encerrar período
                              </Button>
                            )}
                          </div>
                        </div>
                      </section>
                      <OfferTable
                        offers={offers}
                        remove={
                          period.status === "PLANEJADO"
                            ? (id) => {
                                void run(async () => {
                                  await api(`/admin/ofertas/${id}`, "DELETE");
                                });
                              }
                            : undefined
                        }
                        busy={busy}
                      />
                    </>
                  ) : (
                    <Empty text="Crie um período para começar o planejamento do semestre." />
                  )}
                </>
              )}
              {tab === "historico" && (
                <section>
                  <h2 className="mb-4 text-lg font-semibold">
                    Matrículas registradas
                  </h2>
                  {data.matriculas.length ? (
                    <div className="space-y-4">
                      {data.matriculas.map((m) => (
                        <article
                          key={m.id}
                          className="rounded-xl border border-slate-200 bg-white p-5"
                        >
                          <div className="flex justify-between">
                            <h3 className="font-semibold">
                              Semestre{" "}
                              {
                                data.periodos.find((p) => p.id === m.periodoId)
                                  ?.nome
                              }
                            </h3>
                            <span className="text-xs text-slate-400">
                              Revisão {m.revisao}
                            </span>
                          </div>
                          <p className="mt-3 text-sm text-slate-500">
                            Obrigatórias:{" "}
                            {m.obrigatorias
                              .map(
                                (id) =>
                                  data.ofertas.find((o) => o.oferta.id === id)
                                    ?.disciplina,
                              )
                              .join(", ") ||
                              "Nenhuma (cancelamento total ou turmas canceladas)"}
                          </p>
                          <p className="mt-2 text-sm text-slate-500">
                            Alternativas:{" "}
                            {m.alternativas
                              .map(
                                (id) =>
                                  data.ofertas.find((o) => o.oferta.id === id)
                                    ?.disciplina,
                              )
                              .join(", ") || "Nenhuma"}
                          </p>
                          <p className="mt-3 text-xs text-slate-400">
                            Atualizada em {date(m.atualizadaEm)}
                          </p>
                        </article>
                      ))}
                    </div>
                  ) : (
                    <Empty text="Suas matrículas aparecerão aqui após a primeira seleção." />
                  )}
                  <h2 className="mt-8 mb-4 text-lg font-semibold">
                    Notificações de cobrança
                  </h2>
                  <Billing data={data} />
                </section>
              )}
              {tab === "cobrancas" && (
                <>
                  <h2 className="mb-2 text-lg font-semibold">
                    Notificações para o sistema de cobranças
                  </h2>
                  <p className="mb-5 text-sm text-slate-500">
                    Cada revisão contém as disciplinas que devem ser cobradas.
                    Pendências são reenviadas automaticamente quando o serviço
                    está configurado e disponível.
                  </p>
                  <Billing data={data} />
                </>
              )}
            </>
          )}
          <footer className="mt-10 flex flex-wrap justify-between gap-2 border-t border-slate-200 pt-5 text-xs text-slate-400">
            <span>EnrollmentCore · Sistema de Matrículas</span>
            <span>Dados sincronizados com a API da instituição</span>
          </footer>
        </main>
      </div>
      {form && (
        <FormModal
          spec={form}
          close={() => {
            setForm(null);
            setMessage(null);
          }}
          busy={busy}
          run={run}
          error={message?.error ? message.text : undefined}
        />
      )}
    </div>
  );
}
function SectionHeader({
  title,
  action,
  onClick,
}: {
  title: string;
  action: string;
  onClick: () => void;
}) {
  return (
    <div className="mb-5 flex flex-wrap items-center justify-between gap-4">
      <h2 className="text-lg font-semibold">{title}</h2>
      <Button onClick={onClick}>
        <Icon name="plus" />
        {action}
      </Button>
    </div>
  );
}
function OfferTable({
  offers,
  remove,
  busy,
}: {
  offers: OfertaView[];
  remove?: (id: string) => void;
  busy?: boolean;
}) {
  if (!offers.length)
    return (
      <Empty text="Nenhuma disciplina neste currículo. Adicione disciplinas no planejamento." />
    );
  return (
    <div className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
      <table className="w-full text-left text-sm">
        <thead className="bg-slate-50 text-slate-500">
          <tr>
            {[
              "Disciplina / curso",
              "Professor",
              "Créditos",
              "Inscritos",
              "Situação",
              ...(remove ? ["Ações"] : []),
            ].map((h) => (
              <th key={h} className="p-4 font-medium">
                {h}
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {offers.map((o) => (
            <tr key={o.oferta.id} className="border-t border-slate-100">
              <td className="p-4">
                <p className="font-semibold">{o.disciplina}</p>
                <p className="mt-1 text-xs text-slate-500">{o.curso}</p>
              </td>
              <td className="p-4">{o.professor}</td>
              <td className="p-4">{o.oferta.creditos}</td>
              <td className="p-4">{o.inscritos} / 60</td>
              <td className="p-4">
                <Badge value={o.oferta.status} />
              </td>
              {remove && (
                <td className="p-4">
                  <Button
                    secondary
                    disabled={busy}
                    onClick={() => remove(o.oferta.id)}
                  >
                    Remover
                  </Button>
                </td>
              )}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
function Billing({ data }: { data: Painel }) {
  if (!data.cobrancas.length)
    return <Empty text="Ainda não há notificações de cobrança." />;
  return (
    <div className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
      <table className="w-full text-left text-sm">
        <thead className="bg-slate-50 text-slate-500">
          <tr>
            {[
              "Data / semestre",
              "Aluno",
              "Revisão",
              "Disciplinas",
              "Entrega",
              "Tentativas",
            ].map((h) => (
              <th key={h} className="p-4 font-medium">
                {h}
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {[...data.cobrancas]
            .sort((a, b) => b.criadoEm.localeCompare(a.criadoEm))
            .map((e) => {
              const a = data.alunos.find((a) => a.id === e.alunoId);
              const u =
                data.pessoas.find((u) => u.id === a?.usuarioId) || data.usuario;
              return (
                <tr key={e.id} className="border-t border-slate-100">
                  <td className="p-4">
                    {date(e.criadoEm)}
                    <p className="mt-1 text-xs text-slate-500">
                      {data.periodos.find((p) => p.id === e.periodoId)?.nome}
                    </p>
                  </td>
                  <td className="p-4">
                    {u.nome} {u.sobrenome}
                  </td>
                  <td className="p-4">{e.revisao}</td>
                  <td className="p-4">{e.ofertas.length}</td>
                  <td className="p-4">
                    <Badge value={e.status} />
                    {e.erro && (
                      <p className="mt-1 max-w-52 text-xs text-slate-500">
                        {e.erro}
                      </p>
                    )}
                  </td>
                  <td className="p-4">{e.tentativas}</td>
                </tr>
              );
            })}
        </tbody>
      </table>
    </div>
  );
}
