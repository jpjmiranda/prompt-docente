"use strict";

const $ = (sel, raiz = document) => raiz.querySelector(sel);
const $$ = (sel, raiz = document) => [...raiz.querySelectorAll(sel)];

const EXEMPLO = "faça uma prova de frações para os meus alunos";
const ROTULO_GRAVIDADE = { ALTA: "Atenção", MEDIA: "Cuidado", INFO: "Dica" };

async function api(caminho, corpo) {
  const opcoes = corpo === undefined ? {} : {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(corpo),
  };
  const resp = await fetch(caminho, opcoes);
  const dados = await resp.json().catch(() => ({}));
  if (!resp.ok) throw new Error(dados.erro || "Não foi possível concluir. Tente de novo.");
  return dados;
}

function avisar(texto) {
  const t = $("#toast");
  t.textContent = texto;
  t.hidden = false;
  clearTimeout(avisar.timer);
  avisar.timer = setTimeout(() => { t.hidden = true; }, 2400);
}

function el(tag, props = {}, ...filhos) {
  const n = document.createElement(tag);
  Object.assign(n, props);
  filhos.flat().forEach((f) => f != null && n.append(f));
  return n;
}

/* ---------- preferências: tema e tamanho da letra ---------- */
const raiz = document.documentElement;
function guardar(chave, valor) {
  try { localStorage.setItem(chave, valor); } catch (_) { /* sem armazenamento */ }
}
function atualizarBotoesPreferencia() {
  const escuro = raiz.dataset.theme === "dark";
  const grande = raiz.dataset.fonte === "grande";
  const bTema = $("#btn-tema");
  bTema.textContent = escuro ? "Tema claro" : "Tema escuro";
  bTema.setAttribute("aria-pressed", String(escuro));
  const bFonte = $("#btn-fonte");
  bFonte.textContent = grande ? "A− Letra normal" : "A+ Letra maior";
  bFonte.setAttribute("aria-pressed", String(grande));
}
$("#btn-tema").addEventListener("click", () => {
  const escuro = raiz.dataset.theme !== "dark";
  if (escuro) raiz.dataset.theme = "dark"; else delete raiz.dataset.theme;
  guardar("tema", escuro ? "dark" : "light");
  atualizarBotoesPreferencia();
});
$("#btn-fonte").addEventListener("click", () => {
  const grande = raiz.dataset.fonte !== "grande";
  if (grande) raiz.dataset.fonte = "grande"; else delete raiz.dataset.fonte;
  guardar("fonte", grande ? "grande" : "normal");
  atualizarBotoesPreferencia();
});
atualizarBotoesPreferencia();

/* ---------- abas ---------- */
const abas = $$('[role="tab"]');
function abrirAba(aba, foco = false) {
  abas.forEach((a) => {
    const ativa = a === aba;
    a.setAttribute("aria-selected", String(ativa));
    a.tabIndex = ativa ? 0 : -1;
    $("#" + a.getAttribute("aria-controls")).hidden = !ativa;
  });
  if (foco) aba.focus();
  try { localStorage.setItem("aba", aba.id); } catch (_) { /* sem armazenamento */ }
}
abas.forEach((a, i) => {
  a.addEventListener("click", () => abrirAba(a));
  a.addEventListener("keydown", (e) => {
    const passo = e.key === "ArrowRight" ? 1 : e.key === "ArrowLeft" ? -1 : 0;
    if (passo) abrirAba(abas[(i + passo + abas.length) % abas.length], true);
  });
});
try {
  const salva = localStorage.getItem("aba");
  if (salva && $("#" + salva)) abrirAba($("#" + salva));
} catch (_) { /* sem armazenamento */ }

/* ---------- copiar ---------- */
document.addEventListener("click", async (e) => {
  const b = e.target.closest(".copiar");
  if (!b) return;
  const texto = $("#" + b.dataset.alvo).textContent;
  try {
    await navigator.clipboard.writeText(texto);
    avisar("Copiado!");
  } catch (_) {
    const r = document.createRange();
    r.selectNodeContents($("#" + b.dataset.alvo));
    getSelection().removeAllRanges();
    getSelection().addRange(r);
    avisar("Selecionado. Use Ctrl+C para copiar.");
  }
});

/* ---------- analisar ---------- */
const entrada = $("#entrada-prompt");
entrada.addEventListener("input", () => { $("#contador").textContent = `${entrada.value.length} / 8000`; });
$("#btn-exemplo").addEventListener("click", () => {
  entrada.value = EXEMPLO;
  entrada.dispatchEvent(new Event("input"));
  analisar();
});
$("#btn-analisar").addEventListener("click", analisar);
entrada.addEventListener("keydown", (e) => {
  if (e.key === "Enter" && (e.ctrlKey || e.metaKey)) analisar();
});

function corDaNota(nota) {
  if (nota >= 80) return "var(--ok)";
  if (nota >= 55) return "var(--primaria)";
  if (nota >= 30) return "var(--falta)";
  return "var(--alta)";
}

async function analisar() {
  const prompt = entrada.value.trim();
  if (!prompt) {
    avisar("Escreva ou cole um prompt primeiro.");
    entrada.focus();
    return;
  }
  const botao = $("#btn-analisar");
  botao.disabled = true;
  botao.textContent = "Analisando…";
  try {
    mostrarAnalise(await api("/api/prompts/analisar", { prompt }));
  } catch (err) {
    avisar(err.message);
  } finally {
    botao.disabled = false;
    botao.textContent = "Analisar";
  }
}

function mostrarAnalise(r) {
  $("#resultado").hidden = false;
  $("#bloco-melhorado").hidden = false;
  $("#saida-ia-bloco").hidden = true;

  const medidor = $("#medidor");
  medidor.style.setProperty("--pct", r.nota);
  medidor.style.setProperty("--cor-nota", corDaNota(r.nota));
  medidor.setAttribute("aria-label", `Nota ${r.nota} de 100`);
  $("#nota").textContent = r.nota;
  $("#nivel").textContent = r.nivel;
  const faltam = r.criterios.filter((c) => !c.atendido).length;
  $("#resumo").textContent = faltam === 0
    ? "Seu prompt tem todos os elementos. Agora é conferir a resposta da IA."
    : `Faltam ${faltam} de ${r.criterios.length} elementos. Veja as dicas abaixo.`;

  const alertas = $("#alertas");
  alertas.replaceChildren(...r.alertas.map((a) => el("div", { className: `alerta ${a.gravidade}` },
    el("strong", { textContent: ROTULO_GRAVIDADE[a.gravidade] }),
    a.mensagem,
    a.trecho ? el("span", {}, " Trecho: ", el("span", { className: "trecho", textContent: a.trecho })) : null)));

  $("#criterios").replaceChildren(...r.criterios.map((c) => el("li", { className: c.atendido ? "ok" : "falta" },
    el("span", { className: "icone", textContent: c.atendido ? "✓" : "○", ariaHidden: "true" }),
    el("div", {},
      el("span", { textContent: c.nome }),
      el("span", { className: "peso", textContent: `${c.peso} pts` }),
      el("span", { className: "visualmente-oculto", textContent: c.atendido ? " (presente)" : " (falta)" }),
      c.dica ? el("span", { className: "dica", textContent: c.dica }) : null))));

  $("#saida-melhorada").textContent = r.promptMelhorado;
}

/* ---------- melhorar com IA (só aparece se o servidor tiver chave) ---------- */
api("/api/status").then((s) => { $("#btn-ia").hidden = !s.iaDisponivel; }).catch(() => {});
$("#btn-ia").addEventListener("click", async () => {
  const prompt = entrada.value.trim();
  if (!prompt) return;
  const b = $("#btn-ia");
  b.disabled = true;
  b.textContent = "Pedindo à IA…";
  try {
    const r = await api("/api/prompts/melhorar-ia", { prompt });
    $("#saida-ia").textContent = r.texto;
    $("#aviso-ia").textContent = r.aviso || "Revise a sugestão antes de usar.";
    $("#saida-ia-bloco").hidden = false;
  } catch (err) {
    avisar(err.message);
  } finally {
    b.disabled = false;
    b.textContent = "Melhorar com IA";
  }
});

/* ---------- montar ---------- */
const form = $("#form-montar");
function atualizarCamposPorTipo() {
  const tipo = form.elements.tipo.value;
  $$("[data-tipo]", form).forEach((c) => { c.hidden = c.dataset.tipo !== tipo; });
}
form.addEventListener("change", (e) => { if (e.target.name === "tipo") atualizarCamposPorTipo(); });
atualizarCamposPorTipo();

form.addEventListener("submit", async (e) => {
  e.preventDefault();
  const erro = $("#erro-montar");
  erro.hidden = true;
  const dados = Object.fromEntries(new FormData(form));
  if (!dados.tema.trim() || !dados.anoSerie.trim()) {
    erro.textContent = "Preencha pelo menos o ano/série e o tema.";
    erro.hidden = false;
    (dados.anoSerie.trim() ? form.elements.tema : form.elements.anoSerie).focus();
    return;
  }
  const pedido = {};
  for (const [k, v] of Object.entries(dados)) pedido[k] = v.trim() === "" ? null : v.trim();
  if (dados.tipo !== "AULA_DINAMICA") pedido.estrategia = null;
  pedido.numeroAlunos = pedido.numeroAlunos ? Number(pedido.numeroAlunos) : null;
  try {
    const r = await api("/api/prompts/montar", pedido);
    $("#saida-montada").textContent = r.prompt;
    $("#lista-checagem").replaceChildren(...r.checagem.map((t) => el("li", { textContent: t })));
    $("#bloco-montado").hidden = false;
    $("#bloco-montado").scrollIntoView({ behavior: "smooth", block: "start" });
  } catch (err) {
    erro.textContent = err.message;
    erro.hidden = false;
  }
});

function levarParaAnalise(texto) {
  entrada.value = texto;
  entrada.dispatchEvent(new Event("input"));
  abrirAba($("#aba-analisar"));
  analisar();
}
$("#btn-montado-analisar").addEventListener("click", () => levarParaAnalise($("#saida-montada").textContent));

/* ---------- modelos ---------- */
api("/api/modelos").then((modelos) => {
  $("#lista-modelos").replaceChildren(...modelos.map((m) => {
    const idSaida = `modelo-${m.id}`;
    const usar = el("button", { className: "primario", type: "button", textContent: "Usar e analisar" });
    usar.addEventListener("click", () => levarParaAnalise(m.prompt));
    return el("article", { className: "cartao modelo" },
      el("span", { className: "etiqueta", textContent: m.categoria }),
      el("h2", { textContent: m.titulo }),
      el("pre", { className: "saida", id: idSaida, textContent: m.prompt, tabIndex: 0 }),
      el("p", { className: "discreto" }, el("strong", { textContent: "O que checar: " }), m.checar.join("; ") + "."),
      el("div", { className: "botoes" }, usar,
        el("button", { className: "secundario copiar", type: "button", textContent: "Copiar" }, )));
  }));
  // liga os botões "Copiar" de cada modelo ao seu texto
  $$("#lista-modelos .modelo").forEach((card) => { $(".copiar", card).dataset.alvo = $("pre", card).id; });
}).catch(() => {
  $("#lista-modelos").replaceChildren(el("p", { className: "erro", textContent: "Não foi possível carregar os modelos." }));
});
