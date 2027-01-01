// Gera docs/apresentacao/Sobra-apresentacao.pptx
const path = require("path");
const pptxgen = require("pptxgenjs");
const React = require("react");
const ReactDOMServer = require("react-dom/server");
const sharp = require("sharp");
const fa = require("react-icons/fa");
const SKILL = require("fs").readdirSync("/root/.claude/skills/synced").map(d => "/root/.claude/skills/synced/" + d + "/pptx").find(p => require("fs").existsSync(p));
const { applyTheme } = require(SKILL + "/scripts/apply_theme.js");

const REPO = "/home/user/Sobra";
const TELAS = REPO + "/docs/telas/";
const OUT = process.argv[2] || REPO + "/docs/apresentacao/Sobra-apresentacao.pptx";

const THEME = {
  name: "Sobra",
  headFontFace: "Calibri",
  bodyFontFace: "Calibri",
  colors: {
    dk1: "1C1917", lt1: "FFFFFF", dk2: "0F766E", lt2: "CCFBF1",
    accent1: "0D9488", accent2: "0F766E", accent3: "3B82F6", accent4: "F59E0B",
    accent5: "EF4444", accent6: "8B5CF6", hlink: "0F766E", folHlink: "0D9488",
  },
};
const HEX = { teal: "0D9488", tdark: "0F766E", tlight: "CCFBF1", text: "1C1917", muted: "78716C",
  soft: "F2EFEA", border: "E7E5E4", bg: "FAF8F5", blue: "3B82F6", amber: "F59E0B", red: "EF4444",
  green: "10B981", violet: "8B5CF6" };

const pres = new pptxgen();
pres.layout = "LAYOUT_WIDE"; // 13.33 x 7.5
pres.theme = { headFontFace: THEME.headFontFace, bodyFontFace: THEME.bodyFontFace };
pres.title = "Sobra — Apresentação do projeto";
pres.author = "Equipe Sobra";
const C = pres.SchemeColor;
const MUTED = HEX.muted;

// ---------- Layouts ----------
pres.defineSlideMaster({
  title: "CAPA",
  background: { color: C.text2 },
  objects: [
    { placeholder: { options: { name: "title", type: "title", x: 0.7, y: 1.55, w: 6.6, h: 1.4, fontSize: 72, bold: true, color: C.background1, valign: "bottom", align: "left", margin: 0 }, text: "Título" } },
    { placeholder: { options: { name: "body", type: "body", x: 0.7, y: 3.15, w: 6.4, h: 1.3, fontSize: 22, color: C.background2, valign: "top", align: "left", margin: 0 }, text: "Subtítulo" } },
  ],
});
pres.defineSlideMaster({
  title: "CONTEUDO",
  background: { color: C.background1 },
  margin: [0.5, 0.6, 0.6, 0.6],
  objects: [
    { placeholder: { options: { name: "title", type: "title", x: 0.6, y: 0.4, w: 9.9, h: 0.9, fontSize: 34, bold: true, color: C.text2, valign: "middle", align: "left", margin: 0 }, text: "Título" } },
    { text: { text: "Sobra · Apresentação do projeto", options: { x: 0.6, y: 6.95, w: 5, h: 0.3, fontSize: 10, color: MUTED, margin: 0 } } },
  ],
  slideNumber: { x: 12.23, y: 6.95, w: 0.5, h: 0.3, fontSize: 10, color: MUTED, align: "right", margin: 0 },
});
pres.defineSlideMaster({
  title: "FECHO",
  background: { color: C.text2 },
  objects: [
    { placeholder: { options: { name: "title", type: "title", x: 0.7, y: 2.1, w: 7.2, h: 1.4, fontSize: 66, bold: true, color: C.background1, valign: "bottom", align: "left", margin: 0 }, text: "Título" } },
    { placeholder: { options: { name: "body", type: "body", x: 0.7, y: 3.7, w: 7.0, h: 1.6, fontSize: 22, color: C.background2, valign: "top", align: "left", margin: 0 }, text: "Texto" } },
  ],
});

// ---------- Helpers ----------
async function icon(Comp, color, size = 256) {
  const svg = ReactDOMServer.renderToStaticMarkup(React.createElement(Comp, { color: "#" + color, size: String(size) }));
  const buf = await sharp(Buffer.from(svg)).png().toBuffer();
  return "image/png;base64," + buf.toString("base64");
}
const shadow = () => ({ type: "outer", color: "000000", blur: 8, offset: 3, angle: 90, opacity: 0.18 });

// phone screenshot (804x1748) with a dark bezel
function phone(slide, file, x, y, h, name) {
  const w = h * 804 / 1748;
  const b = 0.07;
  slide.addShape(pres.shapes.ROUNDED_RECTANGLE, { x: x - b, y: y - b, w: w + 2 * b, h: h + 2 * b, rectRadius: 0.18, fill: { color: C.text1 }, line: { color: C.text1, width: 0 }, shadow: shadow(), objectName: "moldura " + name });
  slide.addImage({ path: TELAS + file, x, y, w, h, altText: "Tela do app: " + name, objectName: "tela " + name });
  return w;
}
function speaker(slide, who) {
  slide.addShape(pres.shapes.ROUNDED_RECTANGLE, { x: 10.75, y: 0.55, w: 2.0, h: 0.55, rectRadius: 0.27, fill: { color: C.background2 }, line: { color: C.background2, width: 0 }, objectName: "quem fala" });
  slide.addText([{ text: "Fala: ", options: { bold: false } }, { text: who, options: { bold: true } }], { x: 10.75, y: 0.55, w: 2.0, h: 0.55, fontSize: 15, color: C.text2, align: "center", valign: "middle", margin: 0, isTextBox: true, objectName: "quem fala texto" });
}
async function iconCircle(slide, Comp, x, y, d, opts = {}) {
  slide.addShape(pres.shapes.OVAL, { x, y, w: d, h: d, fill: { color: opts.fill || C.background2 }, line: { color: opts.fill || C.background2, width: 0 }, objectName: "círculo ícone" });
  const p = d * 0.26;
  slide.addImage({ data: await icon(Comp, opts.color || HEX.tdark), x: x + p, y: y + p, w: d - 2 * p, h: d - 2 * p, altText: "", objectName: "ícone" });
}
function content(title, section) {
  const s = pres.addSlide({ masterName: "CONTEUDO", sectionTitle: section });
  s.addText(title, { placeholder: "title" });
  return s;
}
function txt(slide, text, o) {
  slide.addText(text, Object.assign({ isTextBox: true, margin: 0, fontSize: 16, color: C.text1, valign: "top" }, o));
}

(async () => {
  // ===== 1. Capa =====
  pres.addSection({ title: "Abertura" });
  let s = pres.addSlide({ masterName: "CAPA", sectionTitle: "Abertura" });
  s.addText("Sobra", { placeholder: "title" });
  s.addText("O app que mostra quanto sobra do seu mês e ajuda você a guardar esse valor nos seus objetivos.", { placeholder: "body" });
  txt(s, [
    { text: "Lucas Rodrigues", options: { breakLine: true } },
    { text: "Vinicius Leandro", options: { breakLine: true } },
    { text: "Pedro Henrique de Castro Paizante" },
  ], { x: 0.7, y: 4.75, w: 6.4, h: 1.15, fontSize: 18, bold: true, color: C.background1 });
  txt(s, "App Android + API em Spring Boot", { x: 0.7, y: 6.35, w: 6.4, h: 0.4, fontSize: 14, color: C.background2 });
  phone(s, "14-objetivos.png", 8.0, 1.35, 5.3, "Objetivos");
  phone(s, "perdidinho-home.png", 10.35, 0.75, 5.9, "Home com o Perdidinho");
  s.addNotes(
`LUCAS — abertura (≈ 1 min)

"Boa noite! Nós somos o Lucas, o Vinicius e o Pedro Henrique, e vamos apresentar o Sobra.

A ideia nasceu de uma pergunta simples que muita gente não sabe responder: quanto do meu salário ainda sobra este mês?

O Sobra é um aplicativo Android de finanças pessoais, com uma API em Spring Boot por trás. Eu vou abrir e também explicar o back end, o Vinicius mostra as telas e o design, e o Pedro Henrique apresenta o nosso assistente, o Perdidinho."`);

  // ===== 2. Como vamos apresentar =====
  s = content("Como vamos apresentar", "Abertura");
  const parts = [
    ["1", "Lucas Rodrigues", "O problema, a ideia e os números do projeto", "≈ 3 min"],
    ["2", "Vinicius Leandro", "As telas, o caminho do usuário e o design", "≈ 4 min"],
    ["3", "Lucas Rodrigues", "O back end: Spring Boot, banco, segurança e Google Play", "≈ 4 min"],
    ["4", "Pedro Henrique", "O Perdidinho, como ele ajuda a guardar e os testes", "≈ 5 min"],
    ["5", "Os três", "Demonstração ao vivo e perguntas", "≈ 5 min"],
  ];
  const cw = 2.2, gap = 0.28, cx0 = 0.6;
  parts.forEach(([n, who, what, t], i) => {
    const x = cx0 + i * (cw + gap), y = 1.75;
    s.addShape(pres.shapes.ROUNDED_RECTANGLE, { x, y, w: cw, h: 4.2, rectRadius: 0.15, fill: { color: i === 4 ? C.background2 : HEX.soft }, line: { color: i === 4 ? C.background2 : HEX.soft, width: 0 }, objectName: "cartão parte " + n });
    s.addShape(pres.shapes.OVAL, { x: x + 0.3, y: y + 0.3, w: 0.75, h: 0.75, fill: { color: C.accent1 }, line: { color: C.accent1, width: 0 }, objectName: "número " + n });
    txt(s, n, { x: x + 0.3, y: y + 0.3, w: 0.75, h: 0.75, fontSize: 24, bold: true, color: C.background1, align: "center", valign: "middle" });
    txt(s, who, { x: x + 0.3, y: y + 1.3, w: cw - 0.5, h: 0.8, fontSize: 18, bold: true, color: C.text2, valign: "top" });
    txt(s, what, { x: x + 0.3, y: y + 2.15, w: cw - 0.5, h: 1.3, fontSize: 15, color: C.text1 });
    txt(s, t, { x: x + 0.3, y: y + 3.6, w: cw - 0.5, h: 0.35, fontSize: 14, bold: true, color: MUTED });
  });
  txt(s, "Cerca de 20 minutos. Quem não está falando controla o emulador.", { x: 0.6, y: 6.25, w: 11, h: 0.4, fontSize: 14, color: MUTED });
  s.addNotes(
`LUCAS (≈ 30 s)

"A apresentação tem cinco partes. Eu começo com o problema e a ideia. Depois o Vinicius mostra as telas e o design. Eu volto para explicar o back end: a API em Spring Boot, o banco e a segurança. O Pedro Henrique apresenta o Perdidinho e os testes. No final, mostramos tudo funcionando no emulador e abrimos para perguntas."`);

  // ===== 3. Problema e ideia =====
  pres.addSection({ title: "Lucas — problema e ideia" });
  s = content("O problema e a ideia", "Lucas — problema e ideia");
  speaker(s, "Lucas");
  txt(s, "O problema", { x: 0.6, y: 1.6, w: 4.6, h: 0.45, fontSize: 20, bold: true, color: C.text1 });
  const probs = [
    [fa.FaQuestionCircle, "Não saber quanto ainda pode gastar no mês"],
    [fa.FaCoins, "Gastos pequenos e repetidos que somam muito"],
    [fa.FaBullseye, "Metas que nunca saem do papel"],
    [fa.FaTable, "Planilha dá trabalho; o banco só mostra extrato"],
  ];
  for (let i = 0; i < probs.length; i++) {
    const y = 2.25 + i * 1.0;
    await iconCircle(s, probs[i][0], 0.6, y, 0.7, { fill: HEX.soft, color: HEX.muted });
    txt(s, probs[i][1], { x: 1.5, y, w: 3.7, h: 0.7, fontSize: 16, valign: "middle" });
  }
  // solução card
  s.addShape(pres.shapes.ROUNDED_RECTANGLE, { x: 5.55, y: 1.6, w: 4.3, h: 4.95, rectRadius: 0.15, fill: { color: C.background2 }, line: { color: C.background2, width: 0 }, objectName: "cartão solução" });
  txt(s, "A solução: o Sobra", { x: 5.85, y: 1.85, w: 3.8, h: 0.45, fontSize: 20, bold: true, color: C.text2 });
  txt(s, "Uma pergunta central:", { x: 5.85, y: 2.45, w: 3.8, h: 0.35, fontSize: 16 });
  txt(s, "quanto sobra este mês?", { x: 5.85, y: 2.8, w: 3.8, h: 0.5, fontSize: 22, bold: true, italic: true, color: C.text2 });
  txt(s, [
    { text: "Você informa a renda e registra os gastos", options: { bullet: true, breakLine: true } },
    { text: "O app calcula na hora o disponível", options: { bullet: true, breakLine: true } },
    { text: "O que sobra vira aporte nos objetivos", options: { bullet: true, breakLine: true } },
    { text: "O Perdidinho avisa e dá dicas", options: { bullet: true } },
  ], { x: 5.85, y: 3.5, w: 3.8, h: 2.8, fontSize: 16, paraSpaceAfter: 8 });
  phone(s, "10-home.png", 10.55, 1.6, 4.95, "Home");
  s.addNotes(
`LUCAS (≈ 1 min 30 s)

"Muita gente recebe o salário e, no fim do mês, não sabe para onde o dinheiro foi. Planilha dá trabalho, e o app do banco mostra o extrato, não um planejamento.

O Sobra resolve isso com uma pergunta central: quanto sobra este mês? A pessoa informa a renda, registra os gastos e o app mostra na hora quanto ainda está disponível. O que sobra pode virar aporte num objetivo, como uma viagem ou uma reserva de emergência.

O público são jovens e adultos começando a organizar a vida financeira: estudantes e quem acabou de entrar no mercado de trabalho. Tudo em português e em reais."`);

  // ===== 4. Números =====
  s = content("O Sobra em números", "Lucas — problema e ideia");
  speaker(s, "Lucas");
  const stats = [["24", "telas no app"], ["25", "rotas na API REST"], ["10", "tabelas no PostgreSQL"], ["355", "testes automáticos"]];
  stats.forEach(([n, l], i) => {
    const x = 0.6 + i * 3.08;
    txt(s, n, { x, y: 1.7, w: 2.8, h: 1.2, fontSize: 66, bold: true, color: C.accent1 });
    txt(s, l, { x, y: 2.9, w: 2.8, h: 0.4, fontSize: 16, color: MUTED });
  });
  const feats = [
    [fa.FaWallet, "Renda e gastos", "Renda do mês, limite por categoria, registrar, editar e apagar despesas."],
    [fa.FaBullseye, "Objetivos", "Meta com valor e prazo, aporte sugerido, progresso e previsão de chegada."],
    [fa.FaChartLine, "Simulação", "Quanto um valor guardado todo mês rende com juros compostos."],
  ];
  for (let i = 0; i < feats.length; i++) {
    const x = 0.6 + i * 4.1, y = 3.85;
    s.addShape(pres.shapes.ROUNDED_RECTANGLE, { x, y, w: 3.8, h: 2.55, rectRadius: 0.15, fill: { color: HEX.soft }, line: { color: HEX.soft, width: 0 }, objectName: "cartão " + feats[i][1] });
    await iconCircle(s, feats[i][0], x + 0.3, y + 0.3, 0.7);
    txt(s, feats[i][1], { x: x + 1.2, y: y + 0.3, w: 2.4, h: 0.7, fontSize: 20, bold: true, color: C.text1, valign: "middle" });
    txt(s, feats[i][2], { x: x + 0.3, y: y + 1.2, w: 3.2, h: 1.2, fontSize: 15 });
  }
  s.addNotes(
`LUCAS (≈ 1 min)

"Em números: são 24 telas no app, 25 rotas na API, 10 tabelas no banco e 355 testes automáticos, 252 no app e 103 na API.

O app faz três coisas principais. Controla a renda e os gastos do mês. Cuida dos objetivos, mostrando quanto guardar e quando a pessoa chega lá. E simula quanto um dinheiro guardado todo mês rende.

Agora o Vinicius vai mostrar as telas."`);

  // ===== 5. Fluxo =====
  pres.addSection({ title: "Vinicius — app e design" });
  s = content("O caminho do usuário", "Vinicius — app e design");
  speaker(s, "Vinicius");
  const flow = [["01-splash.png", "Abertura"], ["02-onboarding-p1.png", "Boas-vindas"], ["03-login.png", "Entrar ou cadastrar"], ["08-renda.png", "Renda do mês"], ["09-categorias.png", "Limite por categoria"], ["10-home.png", "Home"]];
  const ph = 3.9, pw = ph * 804 / 1748, fgap = (12.13 - 6 * pw) / 5;
  flow.forEach(([f, l], i) => {
    const x = 0.6 + i * (pw + fgap);
    phone(s, f, x, 1.75, ph, l);
    txt(s, l, { x: x - 0.15, y: 5.85, w: pw + 0.3, h: 0.4, fontSize: 14, bold: true, align: "center", color: C.text1 });
    if (i < 5) txt(s, "›", { x: x + pw + 0.02, y: 3.35, w: fgap - 0.04, h: 0.6, fontSize: 30, bold: true, color: C.accent1, align: "center", valign: "middle" });
  });
  txt(s, "Depois da Home, a barra inferior leva a Gastos, Objetivos, Simular e Perfil. Quem já entrou abre direto na Home.", { x: 0.6, y: 6.35, w: 11.5, h: 0.4, fontSize: 14, color: MUTED });
  s.addNotes(
`VINICIUS (≈ 1 min)

"O app foi feito em Kotlin com Jetpack Compose, que é a forma moderna de criar telas no Android, seguindo o protótipo do Figma que mostramos ao professor.

O caminho é simples: a pessoa abre o app, vê as boas-vindas, cria a conta, informa a renda e, se quiser, quanto pretende gastar em cada categoria. Aí cai na Home. Da Home, a barra de baixo leva para Gastos, Objetivos, Simular e Perfil. Quem já está logado abre direto na Home."`);

  // ===== 6. Telas principais =====
  s = content("As telas principais", "Vinicius — app e design");
  speaker(s, "Vinicius");
  const mains = [
    ["10-home.png", "Home", "Renda, gastos e o disponível do mês"],
    ["12-gastos.png", "Gastos", "Despesas por dia; tocar edita ou apaga"],
    ["14-objetivos.png", "Objetivos", "Progresso e aporte sugerido"],
    ["19-resultado-simulacao.png", "Simular", "Quanto o dinheiro rende no tempo"],
  ];
  const mh = 3.95, mw = mh * 804 / 1748, mgap = (12.13 - 4 * 2.75) / 3;
  mains.forEach(([f, t, d], i) => {
    const colx = 0.6 + i * (2.75 + mgap);
    phone(s, f, colx + (2.75 - mw) / 2, 1.65, mh, t);
    txt(s, t, { x: colx, y: 5.8, w: 2.75, h: 0.4, fontSize: 18, bold: true, align: "center", color: C.text2 });
    txt(s, d, { x: colx, y: 6.2, w: 2.75, h: 0.6, fontSize: 14, align: "center", color: C.text1 });
  });
  s.addNotes(
`VINICIUS (≈ 1 min 30 s)

"Na Home a pessoa vê a renda, quanto já gastou e o disponível, com uma barra mostrando quanto da renda já foi usado.

Em Gastos ficam as despesas do mês separadas por dia. Tocando numa despesa dá para editar ou apagar.

Em Objetivos a pessoa cria metas, faz aportes e vê o progresso e quando vai chegar lá.

E em Simular ela descobre quanto um dinheiro guardado todo mês rende com o tempo."`);

  // ===== 7. Design =====
  s = content("Design e acessibilidade", "Vinicius — app e design");
  speaker(s, "Vinicius");
  txt(s, "Cores do app", { x: 0.6, y: 1.6, w: 4, h: 0.45, fontSize: 20, bold: true });
  const sw = [[HEX.teal, "Teal", "cor da marca"], [HEX.tdark, "Teal escuro", "só onde há texto"], [HEX.tlight, "Teal claro", "destaques"], [HEX.bg, "Fundo", "todas as telas"]];
  sw.forEach(([c, n, d], i) => {
    const y = 2.2 + i * 0.75;
    s.addShape(pres.shapes.ROUNDED_RECTANGLE, { x: 0.6, y, w: 0.55, h: 0.55, rectRadius: 0.1, fill: { color: c }, line: { color: HEX.border, width: 1 }, objectName: "amostra " + n });
    txt(s, [{ text: n + "  ", options: { bold: true } }, { text: d, options: { color: MUTED } }], { x: 1.35, y, w: 3.3, h: 0.55, fontSize: 15, valign: "middle" });
  });
  txt(s, "Categorias", { x: 0.6, y: 5.3, w: 4, h: 0.35, fontSize: 15, bold: true });
  [[HEX.blue, "Alimentação"], [HEX.amber, "Transporte"], [HEX.red, "Saúde"], [HEX.green, "Lazer"], [HEX.violet, "Outros"]].forEach(([c, n], i) => {
    const x = 0.6 + (i % 3) * 1.45, y = 5.75 + Math.floor(i / 3) * 0.42;
    s.addShape(pres.shapes.OVAL, { x, y: y + 0.08, w: 0.2, h: 0.2, fill: { color: c }, line: { color: c, width: 0 }, objectName: "cor " + n });
    txt(s, n, { x: x + 0.28, y, w: 1.15, h: 0.36, fontSize: 12, valign: "middle" });
  });
  txt(s, "Fonte Manrope em todo o app", { x: 0.6, y: 6.55, w: 4.2, h: 0.3, fontSize: 12, color: MUTED });
  // contraste
  s.addShape(pres.shapes.ROUNDED_RECTANGLE, { x: 5.0, y: 1.6, w: 4.6, h: 2.35, rectRadius: 0.15, fill: { color: C.background2 }, line: { color: C.background2, width: 0 }, objectName: "cartão contraste" });
  txt(s, "Contraste do texto branco", { x: 5.3, y: 1.8, w: 4.0, h: 0.4, fontSize: 16, bold: true, color: C.text2 });
  txt(s, [{ text: "3,74", options: { color: MUTED } }, { text: "  →  ", options: { color: C.text2 } }, { text: "5,47", options: { color: C.text2 } }], { x: 5.3, y: 2.25, w: 4.0, h: 0.95, fontSize: 48, bold: true });
  txt(s, "Acima do mínimo da WCAG (4,5) para ler bem", { x: 5.3, y: 3.25, w: 4.0, h: 0.5, fontSize: 14 });
  const a11y = [
    [fa.FaUniversalAccess, "Botões e ícones com descrição para leitor de tela"],
    [fa.FaPause, "Animações respeitam \"reduzir animações\""],
    [fa.FaRedo, "Carregando, lista vazia, erro com \"Tentar novamente\""],
  ];
  for (let i = 0; i < a11y.length; i++) {
    const y = 4.25 + i * 0.8;
    await iconCircle(s, a11y[i][0], 5.0, y, 0.6);
    txt(s, a11y[i][1], { x: 5.8, y, w: 3.8, h: 0.6, fontSize: 14, valign: "middle" });
  }
  phone(s, "13-novo-gasto.png", 10.55, 1.6, 4.95, "Nova despesa");
  s.addNotes(
`VINICIUS (≈ 1 min 30 s)

"As cores vieram do Figma e são as mesmas em todas as telas. O Teal é a cor da marca e cada categoria tem a sua cor. A fonte é a Manrope.

Um cuidado importante foi a acessibilidade. O texto branco em cima do Teal tinha contraste baixo, 3,74. Usamos um Teal mais escuro só onde tem texto e chegamos a 5,47, acima do mínimo recomendado, que é 4,5.

Os botões têm descrição para leitores de tela, as animações respeitam a opção de reduzir animações do celular, e cuidamos dos momentos em que algo dá errado: carregando, lista vazia, erro com botão de tentar de novo e sessão expirada.

Agora o Lucas volta para explicar o que acontece por trás das telas."`);

  // ===== 8. Arquitetura =====
  pres.addSection({ title: "Lucas — back end" });
  s = content("Como as partes conversam", "Lucas — back end");
  speaker(s, "Lucas");
  const boxes = [
    [fa.FaMobileAlt, "App Android", "Kotlin + Compose", ["Telas e ViewModels", "Repositórios chamam a API", "Guarda o token da sessão"]],
    [fa.FaServer, "API Spring Boot", "Java 21", ["Filtros: log, token, limite", "Controllers e Services", "Repositories com JPA"]],
    [fa.FaDatabase, "PostgreSQL 16", "Banco relacional", ["10 tabelas", "Criadas pelo Flyway", "Restrições e índices"]],
  ];
  const bw = 3.35, bgap = (12.13 - 3 * bw) / 2;
  for (let i = 0; i < 3; i++) {
    const [I, t, sub, items] = boxes[i];
    const x = 0.6 + i * (bw + bgap), y = 1.65;
    s.addShape(pres.shapes.ROUNDED_RECTANGLE, { x, y, w: bw, h: 3.2, rectRadius: 0.15, fill: { color: i === 1 ? C.background2 : HEX.soft }, line: { color: i === 1 ? C.background2 : HEX.soft, width: 0 }, objectName: "caixa " + t });
    await iconCircle(s, I, x + 0.3, y + 0.3, 0.7, { fill: i === 1 ? "FFFFFF" : HEX.tlight });
    txt(s, t, { x: x + 1.15, y: y + 0.28, w: bw - 1.3, h: 0.45, fontSize: 19, bold: true, color: C.text2 });
    txt(s, sub, { x: x + 1.15, y: y + 0.72, w: bw - 1.3, h: 0.35, fontSize: 14, color: MUTED });
    txt(s, items.map((it, k) => ({ text: it, options: { bullet: true, breakLine: k < items.length - 1 } })), { x: x + 0.3, y: y + 1.3, w: bw - 0.55, h: 1.7, fontSize: 15, paraSpaceAfter: 6 });
    if (i < 2) txt(s, i === 0 ? "HTTP + JSON" : "SQL", { x: x + bw, y: y + 1.2, w: bgap, h: 0.35, fontSize: 11, bold: true, color: MUTED, align: "center" });
    if (i < 2) txt(s, "⇄", { x: x + bw, y: y + 1.5, w: bgap, h: 0.5, fontSize: 24, bold: true, color: C.accent1, align: "center", valign: "middle" });
  }
  txt(s, "Cada pedido passa pelas camadas:", { x: 0.6, y: 5.15, w: 6, h: 0.35, fontSize: 15, bold: true });
  const layers = ["RequisicaoFilter", "AutenticacaoFilter", "Controller", "Service", "Repository", "Banco"];
  const lw = 1.72, lgap = (12.13 - 6 * lw) / 5;
  layers.forEach((l, i) => {
    const x = 0.6 + i * (lw + lgap);
    s.addShape(pres.shapes.ROUNDED_RECTANGLE, { x, y: 5.65, w: lw, h: 0.55, rectRadius: 0.27, fill: { color: i === 5 ? C.accent1 : "FFFFFF" }, line: { color: C.accent1, width: 1.25 }, objectName: "camada " + l });
    txt(s, l, { x, y: 5.65, w: lw, h: 0.55, fontSize: 12, bold: true, align: "center", valign: "middle", color: i === 5 ? C.background1 : C.text2 });
    if (i < 5) txt(s, "›", { x: x + lw, y: 5.65, w: lgap, h: 0.55, fontSize: 20, bold: true, color: C.accent1, align: "center", valign: "middle" });
  });
  txt(s, "Todo erro volta no mesmo formato JSON. Dinheiro trafega como texto para não perder centavos.", { x: 0.6, y: 6.38, w: 11.5, h: 0.35, fontSize: 13, color: MUTED });
  s.addNotes(
`LUCAS (≈ 2 min)

"Por trás das telas existe uma API REST em Java 21 com Spring Boot. O app não guarda os dados nem faz as contas: ele pede para a API e mostra o que ela responde.

O app conversa com a API por HTTP e JSON, no endereço /api/v1. A API guarda tudo num banco PostgreSQL com 10 tabelas, que são criadas pelo Flyway, uma ferramenta que versiona o banco.

Dentro da API, cada pedido passa por camadas. Primeiro dois filtros: um registra o pedido e outro confere o token da sessão. Depois o Controller recebe a rota, o Service aplica as regras de negócio e o Repository, com Spring Data JPA, fala com o banco.

Dois detalhes: todo erro volta no mesmo formato, e o dinheiro trafega como texto e é tratado com BigDecimal, para não perder nenhum centavo."`);

  // ===== 9. Segurança e regras =====
  s = content("Segurança e regras de negócio", "Lucas — back end");
  speaker(s, "Lucas");
  const sec = [
    [fa.FaKey, "Senhas com Argon2id", "A senha nunca fica salva em texto, só o resultado do Argon2id."],
    [fa.FaIdBadge, "Token de sessão", "O login devolve um token; a API descobre o usuário por ele."],
    [fa.FaUserShield, "Cada um vê só o seu", "Toda consulta filtra pelo dono do token. Há testes que tentam o contrário."],
    [fa.FaStopwatch, "Limite de tentativas", "Muitas tentativas de login seguidas recebem o erro 429."],
  ];
  for (let i = 0; i < sec.length; i++) {
    const y = 1.6 + i * 1.22;
    await iconCircle(s, sec[i][0], 0.6, y, 0.75);
    txt(s, sec[i][1], { x: 1.55, y: y - 0.02, w: 5.4, h: 0.4, fontSize: 18, bold: true });
    txt(s, sec[i][2], { x: 1.55, y: y + 0.38, w: 5.4, h: 0.7, fontSize: 15, color: C.text1 });
  }
  s.addShape(pres.shapes.ROUNDED_RECTANGLE, { x: 7.5, y: 1.6, w: 5.23, h: 4.85, rectRadius: 0.15, fill: { color: C.text2 }, line: { color: C.text2, width: 0 }, shadow: shadow(), objectName: "cartão simulação" });
  txt(s, "Exemplo de regra: a simulação", { x: 7.85, y: 1.9, w: 4.6, h: 0.4, fontSize: 18, bold: true, color: C.background2 });
  txt(s, [
    { text: "R$ 1.000 iniciais", options: { breakLine: true } },
    { text: "+ R$ 500 por mês", options: { breakLine: true } },
    { text: "× 24 meses a 0,96% ao mês" },
  ], { x: 7.85, y: 2.5, w: 4.6, h: 1.3, fontSize: 20, color: C.background1, paraSpaceAfter: 4 });
  txt(s, "R$ 14.680,67", { x: 7.85, y: 3.95, w: 4.6, h: 0.95, fontSize: 48, bold: true, color: C.background1 });
  txt(s, "Juros compostos calculados na API, com a taxa gravada em cada simulação. Esse valor é conferido por um teste.", { x: 7.85, y: 4.95, w: 4.6, h: 1.2, fontSize: 14, color: C.background2 });
  s.addNotes(
`LUCAS (≈ 1 min 30 s)

"Sobre segurança: a senha nunca é salva em texto. Usamos o Argon2id, um algoritmo moderno para guardar senhas.

No login, a API devolve um token. O app envia esse token em cada pedido, e a API descobre quem é o usuário por ele. Toda consulta filtra pelo dono do token, então um usuário nunca vê os dados de outro, e temos testes que tentam fazer isso e precisam falhar. Também limitamos as tentativas de login seguidas.

Um exemplo de regra de negócio é a simulação: mil reais iniciais mais quinhentos por mês, durante 24 meses, a 0,96% ao mês, dá 14.680 reais e 67 centavos. Esse valor exato é conferido por um teste automático.

Agora o Pedro Henrique apresenta o Perdidinho."`);

  // ===== 10. Perdidinho =====
  pres.addSection({ title: "Pedro Henrique — Perdidinho" });
  s = content("O Perdidinho", "Pedro Henrique — Perdidinho");
  speaker(s, "Pedro");
  phone(s, "perdidinho-home.png", 0.75, 1.6, 4.95, "Perdidinho na Home");
  phone(s, "perdidinho-tips-sheet.png", 3.35, 1.6, 4.95, "Lista de dicas");
  txt(s, "Um personagem nas cores do app que acompanha o seu mês e transforma números em conselhos curtos.", { x: 6.35, y: 1.6, w: 6.4, h: 0.85, fontSize: 17, italic: true, color: C.text2 });
  txt(s, "O que ele observa", { x: 6.35, y: 2.65, w: 3.1, h: 0.4, fontSize: 17, bold: true });
  txt(s, [
    { text: "Categoria perto do limite", options: { bullet: true, breakLine: true } },
    { text: "Quanto dá para guardar", options: { bullet: true, breakLine: true } },
    { text: "Maior gasto e gastos repetidos", options: { bullet: true, breakLine: true } },
    { text: "Previsão dos objetivos", options: { bullet: true } },
  ], { x: 6.35, y: 3.1, w: 3.1, h: 2.4, fontSize: 15, paraSpaceAfter: 6 });
  txt(s, "Como ele age", { x: 9.65, y: 2.65, w: 3.1, h: 0.4, fontSize: 17, bold: true });
  txt(s, [
    { text: "Cada dica tem um botão que leva à tela certa", options: { bullet: true, breakLine: true } },
    { text: "Comemora aportes, se preocupa com gastos", options: { bullet: true, breakLine: true } },
    { text: "Dá dicas diferentes em cada tela", options: { bullet: true, breakLine: true } },
    { text: "Pode ser desligado no Perfil", options: { bullet: true } },
  ], { x: 9.65, y: 3.1, w: 3.1, h: 2.6, fontSize: 15, paraSpaceAfter: 6 });
  s.addShape(pres.shapes.ROUNDED_RECTANGLE, { x: 6.35, y: 5.75, w: 6.4, h: 0.8, rectRadius: 0.12, fill: { color: C.background2 }, line: { color: C.background2, width: 0 }, objectName: "nota offline" });
  txt(s, "Tudo roda no celular, com regras escritas por nós. Nenhum dado extra é enviado.", { x: 6.6, y: 5.75, w: 6.0, h: 0.8, fontSize: 15, bold: true, color: C.text2, valign: "middle" });
  s.addNotes(
`PEDRO HENRIQUE (≈ 1 min 30 s)

"Este é o Perdidinho. Ele fica no canto da tela, nas cores do app, e olha os seus números do mês: se uma categoria está perto do limite, quanto dá para guardar, qual foi o maior gasto, se um gasto está se repetindo e quando você vai chegar no seu objetivo.

Cada dica tem um botão que já leva para a tela certa, como 'Fazer aporte' ou 'Ver gastos'. E ele tem personalidade: entra voando, comemora quando você faz um aporte e fica preocupado quando um gasto passa do limite. Em cada tela ele dá dicas diferentes.

Ele não usa inteligência artificial: são regras que nós escrevemos, por isso é previsível, testado e funciona sem internet. E quem não quiser pode desligar no Perfil."`);

  // ===== 11. Ajuda a guardar =====
  s = content("Ele ajuda a guardar dinheiro", "Pedro Henrique — Perdidinho");
  speaker(s, "Pedro");
  const saves = [
    [fa.FaComments, "Perguntar", "\"Posso gastar R$ 80?\" ou \"Quanto posso guardar?\": ele responde com os seus números."],
    [fa.FaFlagCheckered, "Desafios", "Metas curtas, como ficar 7 dias sem delivery, com progresso na hora."],
    [fa.FaCoins, "Troquinho", "Sugere guardar o arredondamento dos gastos num objetivo, com um toque."],
    [fa.FaSeedling, "Nível de poupador", "Quanto mais guarda, mais sobe: Semente, Broto, Poupador, Guardião e Mestre da Sobra."],
  ];
  for (let i = 0; i < 4; i++) {
    const col = i % 2, row = Math.floor(i / 2);
    const x = 0.6 + col * 3.75, y = 1.6 + row * 2.5;
    s.addShape(pres.shapes.ROUNDED_RECTANGLE, { x, y, w: 3.5, h: 2.25, rectRadius: 0.15, fill: { color: HEX.soft }, line: { color: HEX.soft, width: 0 }, objectName: "cartão " + saves[i][1] });
    await iconCircle(s, saves[i][0], x + 0.25, y + 0.25, 0.65);
    txt(s, saves[i][1], { x: x + 1.05, y: y + 0.25, w: 2.3, h: 0.65, fontSize: 18, bold: true, color: C.text2, valign: "middle" });
    txt(s, saves[i][2], { x: x + 0.25, y: y + 1.05, w: 3.05, h: 1.1, fontSize: 14 });
  }
  phone(s, "perdidinho-perguntar.png", 8.35, 1.6, 4.95, "Perguntar");
  phone(s, "perdidinho-desafios.png", 10.85, 1.6, 4.95, "Desafios");
  s.addNotes(
`PEDRO HENRIQUE (≈ 1 min 30 s)

"Para quem quer guardar dinheiro, o Perdidinho ficou mais interativo.

Dá para perguntar para ele: 'posso gastar 80 reais?' ou 'quanto posso guardar este mês?', e ele responde com os números da pessoa.

Ele propõe desafios curtos, como ficar uma semana sem pedir delivery, e mostra o progresso.

Tem o troquinho: ele sugere guardar o arredondamento dos gastos num objetivo, com um toque só.

E quanto mais a pessoa guarda, mais ela sobe de nível: Semente, Broto, Poupador, Guardião, até Mestre da Sobra."`);

  // ===== 12. Conquistas etc =====
  s = content("Conquistas, resumo do mês e lembretes", "Pedro Henrique — Perdidinho");
  speaker(s, "Pedro");
  const eng = [
    ["perdidinho-conquistas.png", "Conquistas", "8 medalhas, como o primeiro aporte"],
    ["perdidinho-resumo-do-mes.png", "Resumo do mês", "Como foi o mês que passou"],
    ["perdidinho-dica-em-gastos.png", "Dica em cada tela", "Fala do que a pessoa está vendo"],
  ];
  eng.forEach(([f, t, d], i) => {
    const colx = 0.6 + i * 2.85;
    const w = 4.2 * 804 / 1748;
    phone(s, f, colx + (2.55 - w) / 2, 1.6, 4.2, t);
    txt(s, t, { x: colx, y: 5.95, w: 2.55, h: 0.35, fontSize: 16, bold: true, align: "center", color: C.text2 });
    txt(s, d, { x: colx, y: 6.3, w: 2.55, h: 0.35, fontSize: 12, align: "center", color: MUTED });
  });
  s.addShape(pres.shapes.ROUNDED_RECTANGLE, { x: 9.3, y: 1.6, w: 3.43, h: 4.95, rectRadius: 0.15, fill: { color: C.background2 }, line: { color: C.background2, width: 0 }, objectName: "cartão lembrete" });
  await iconCircle(s, fa.FaBell, 9.6, 1.9, 0.75, { fill: "FFFFFF" });
  txt(s, "Lembrete diário", { x: 9.6, y: 2.85, w: 2.9, h: 0.45, fontSize: 19, bold: true, color: C.text2 });
  txt(s, "Uma notificação por dia, fora do app, lembrando de registrar os gastos ou avisando que um objetivo está perto.", { x: 9.6, y: 3.35, w: 2.9, h: 1.7, fontSize: 15 });
  txt(s, "O app pede permissão antes, e dá para desligar no Perfil.", { x: 9.6, y: 5.2, w: 2.9, h: 1.0, fontSize: 14, color: C.text2, bold: true });
  s.addNotes(
`PEDRO HENRIQUE (≈ 1 min)

"Para a pessoa voltar sempre, o Perdidinho tem conquistas: são 8 medalhas, como o primeiro aporte ou um mês inteiro no azul, e ele comemora quando uma é desbloqueada.

No começo do mês ele mostra um resumo de como foi o mês anterior. Em cada tela ele fala do que a pessoa está vendo: em Gastos fala de gastos, em Objetivos fala de objetivos.

E existe um lembrete diário, uma notificação fora do app. O app pede permissão antes, e dá para desligar no Perfil."`);

  // ===== 13. Testes =====
  s = content("Testes e qualidade", "Pedro Henrique — Perdidinho");
  speaker(s, "Pedro");
  s.addChart(pres.charts.BAR, [{ name: "Testes", labels: ["Perdidinho (app)", "Outras partes do app", "API com banco real"], values: [199, 53, 103] }], {
    x: 0.6, y: 1.55, w: 6.2, h: 4.2, barDir: "bar",
    chartColors: [HEX.teal], showValue: true, dataLabelPosition: "outEnd", dataLabelFontSize: 14, dataLabelColor: HEX.text, dataLabelFontFace: "+mn-lt",
    catAxisLabelColor: HEX.text, catAxisLabelFontSize: 14, catAxisLabelFontFace: "+mn-lt", valAxisHidden: true,
    valGridLine: { style: "none" }, catGridLine: { style: "none" }, showLegend: false,
    showTitle: true, title: "355 testes automáticos", titleFontSize: 18, titleColor: HEX.tdark, titleFontFace: "+mn-lt",
    barGapWidthPct: 60, valAxisMaxVal: 240,
  });
  txt(s, "Todos passam antes de cada entrega, com um comando.", { x: 0.6, y: 5.9, w: 6.2, h: 0.4, fontSize: 14, color: MUTED });
  const tests = [
    ["Conta e sessão", "Cadastro, login, sessão expirada, excluir conta"],
    ["Home e gastos", "Os números da Home, primeiro e último dia do mês"],
    ["Objetivos e simulação", "Aporte sugerido, previsão, R$ 14.680,67"],
    ["Isolamento", "Usuário B nunca lê nem altera dados do A"],
    ["Perdidinho", "Cada dica, desafio, nível e conquista"],
  ];
  tests.forEach(([a, b], i) => {
    const y = 1.6 + i * 0.95;
    s.addShape(pres.shapes.ROUNDED_RECTANGLE, { x: 7.3, y, w: 5.43, h: 0.8, rectRadius: 0.1, fill: { color: i % 2 ? "FFFFFF" : HEX.soft }, line: { color: HEX.soft, width: 1 }, objectName: "teste " + a });
    txt(s, a, { x: 7.5, y, w: 2.0, h: 0.8, fontSize: 14, bold: true, color: C.text2, valign: "middle" });
    txt(s, b, { x: 9.55, y, w: 3.05, h: 0.8, fontSize: 14, valign: "middle" });
  });
  s.addNotes(
`PEDRO HENRIQUE (≈ 1 min)

"Para ter confiança no que construímos, o projeto tem 355 testes automáticos. 103 são da API e rodam contra um banco de verdade. 252 são do app, e 199 desses só para as regras do Perdidinho.

Os testes conferem a conta e a sessão, os números da Home, o cálculo dos objetivos e da simulação, que um usuário nunca acessa os dados de outro, e cada dica, desafio e conquista do Perdidinho. Antes de cada entrega, tudo precisa passar.

Agora o Lucas fala de como deixamos o app pronto para a loja."`);

  // ===== 14. Google Play =====
  pres.addSection({ title: "Lucas — Google Play" });
  s = content("Pronto para a Google Play", "Lucas — Google Play");
  speaker(s, "Lucas");
  s.addImage({ path: REPO + "/docs/google-play/icone-512.png", x: 0.6, y: 1.65, w: 2.3, h: 2.3, rounding: false, altText: "Ícone do Sobra com o Perdidinho", objectName: "ícone do app" });
  txt(s, "O ícone agora é o Perdidinho", { x: 0.6, y: 4.1, w: 2.3, h: 0.7, fontSize: 14, color: MUTED, align: "center" });
  const ready = [
    [fa.FaBoxOpen, "Versão de loja", "Build release menor e assinado, apontando para a API em HTTPS."],
    [fa.FaTrashAlt, "Excluir conta no app", "A pessoa apaga a conta e todos os dados, como a Google exige."],
    [fa.FaFileAlt, "Política de privacidade", "Página pública explicando quais dados guardamos e por quê."],
    [fa.FaImages, "Ficha da loja", "Textos, ícone e 8 capturas de tela já preparados."],
  ];
  for (let i = 0; i < 4; i++) {
    const col = i % 2, row = Math.floor(i / 2);
    const x = 3.4 + col * 3.25, y = 1.6 + row * 1.85;
    await iconCircle(s, ready[i][0], x, y, 0.65);
    txt(s, ready[i][1], { x: x + 0.8, y, w: 2.3, h: 0.65, fontSize: 16, bold: true, valign: "middle" });
    txt(s, ready[i][2], { x, y: y + 0.75, w: 3.0, h: 0.95, fontSize: 14 });
  }
  s.addShape(pres.shapes.ROUNDED_RECTANGLE, { x: 10.0, y: 1.6, w: 2.73, h: 4.95, rectRadius: 0.15, fill: { color: HEX.soft }, line: { color: HEX.soft, width: 0 }, objectName: "cartão próximos passos" });
  txt(s, "Próximos passos", { x: 10.25, y: 1.85, w: 2.3, h: 0.45, fontSize: 18, bold: true, color: C.text2 });
  txt(s, [
    { text: "Colocar a API num servidor na nuvem", options: { bullet: true, breakLine: true } },
    { text: "E-mail real de recuperação de senha", options: { bullet: true, breakLine: true } },
    { text: "Backup diário do banco", options: { bullet: true, breakLine: true } },
    { text: "Gastos recorrentes automáticos", options: { bullet: true } },
  ], { x: 10.25, y: 2.45, w: 2.3, h: 3.9, fontSize: 14, paraSpaceAfter: 10 });
  txt(s, "Tudo isso está documentado no repositório, em docs/google-play.", { x: 0.6, y: 5.6, w: 9.0, h: 0.4, fontSize: 14, color: MUTED });
  s.addNotes(
`LUCAS (≈ 1 min)

"Deixamos o app pronto para ir para a Google Play. Trocamos o ícone padrão do Android pelo Perdidinho. Criamos a versão de loja, menor e assinada, que conversa com a API por HTTPS.

A Google exige que a pessoa consiga apagar a conta de dentro do app, então fizemos isso: ela confirma a senha e todos os dados são apagados. Também fizemos a política de privacidade e preparamos a ficha da loja, com textos e oito capturas de tela.

Os próximos passos são colocar a API num servidor na nuvem, enviar de verdade o e-mail de recuperação de senha, fazer backup diário do banco e lançar gastos recorrentes sozinhos.

Agora vamos mostrar tudo funcionando."`);

  // ===== 15. Demo =====
  pres.addSection({ title: "Demonstração" });
  s = content("Demonstração ao vivo", "Demonstração");
  const hdr = (t) => ({ text: t, options: { bold: true, color: HEX.tdark, fill: { color: HEX.tlight } } });
  const rows = [
    [hdr("#"), hdr("Quem narra"), hdr("O que fazer no app")],
    ["1", "Lucas", "Abrir o app já logado: Home com renda, gastos, disponível e o Perdidinho chegando"],
    ["2", "Vinicius", "Gastos → +: registrar \"Mercado\", R$ 120,50, Alimentação; ver a Home atualizar"],
    ["3", "Vinicius", "Tocar na despesa, mudar o valor e salvar: o total do mês muda"],
    ["4", "Lucas", "Objetivos: abrir \"Viagem Europa\" e aportar R$ 1.200; ver o anel de progresso"],
    ["5", "Lucas", "Simular: R$ 1.000, R$ 500/mês, 24 meses → R$ 14.680,67; salvar"],
    ["6", "Pedro Henrique", "Tocar no Perdidinho: abrir as dicas e perguntar \"Quanto posso guardar?\""],
    ["7", "Pedro Henrique", "Aceitar um desafio e mostrar as conquistas no Perfil"],
    ["8", "Lucas", "Sair da conta e mostrar que o voltar não entra de novo no app"],
  ];
  s.addTable(rows.map((r, i) => i === 0 ? r : r.map((c, k) => ({ text: c, options: { bold: k === 1, color: k === 1 ? HEX.tdark : HEX.text, fill: { color: i % 2 ? "FFFFFF" : "F7F6F4" } } }))), {
    x: 0.6, y: 1.55, w: 12.13, colW: [0.6, 2.1, 9.43], fontSize: 14, fontFace: undefined, border: { type: "solid", pt: 0.75, color: HEX.border }, rowH: 0.5, valign: "middle", margin: [0.04, 0.12, 0.04, 0.12],
  });
  txt(s, "Antes de começar: banco e API no ar, app logado numa conta com renda, gastos e um objetivo.", { x: 0.6, y: 6.35, w: 11.5, h: 0.4, fontSize: 14, color: MUTED });
  s.addNotes(
`DEMONSTRAÇÃO (≈ 5 min) — quem narra fala, outro colega mexe no emulador.

Checklist antes:
- Banco no ar: docker compose up -d na pasta backend.
- API no ar: ./mvnw spring-boot:run; localhost:8084/api/v1/saude responde {"status":"ok"}.
- App no emulador, logado numa conta com renda, alguns gastos e um objetivo.
- Pelo menos 4 gastos iguais (ex.: "Uber") para aparecer a dica de gasto repetido.
- Se algo falhar, mostrar as capturas nos slides: são as telas reais do app.

LUCAS (passo 1): "Esta é a Home logo depois de entrar."
VINICIUS (passos 2 e 3): registrar e editar uma despesa.
LUCAS (passos 4 e 5): aporte no objetivo e simulação.
PEDRO HENRIQUE (passos 6 e 7): dicas, pergunta, desafio e conquistas.
LUCAS (passo 8): sair da conta.`);

  // ===== 16. Fecho =====
  s = pres.addSlide({ masterName: "FECHO", sectionTitle: "Demonstração" });
  s.addText("Obrigado!", { placeholder: "title" });
  s.addText("Perguntas?", { placeholder: "body" });
  txt(s, [
    { text: "Lucas Rodrigues", options: { breakLine: true } },
    { text: "Vinicius Leandro", options: { breakLine: true } },
    { text: "Pedro Henrique de Castro Paizante" },
  ], { x: 0.7, y: 4.5, w: 6.4, h: 1.15, fontSize: 18, bold: true, color: C.background1 });
  phone(s, "perdidinho-conquista-desbloqueada.png", 9.6, 0.9, 5.7, "Perdidinho comemorando");
  s.addNotes(
`LUCAS — encerramento (≈ 30 s)

"Então esse é o Sobra: um app que responde quanto sobra do mês, ajuda a guardar esse dinheiro em objetivos e tem um assistente que acompanha a pessoa. Por trás dele, uma API em Spring Boot com PostgreSQL, segurança e 355 testes automáticos. Obrigado! Estamos abertos a perguntas."

PERGUNTAS PROVÁVEIS (quem responde):
- Por que Kotlin e não Java no app? Kotlin é a linguagem recomendada pelo Google para Android e o Compose só existe em Kotlin. No back end usamos Java com Spring Boot. (Vinicius)
- Como o app sabe quem está logado? No login a API devolve um token; o app envia em cada pedido. (Lucas)
- Um usuário pode ver os dados de outro? Não. Toda consulta filtra pelo usuário do token, e há testes que tentam isso e precisam falhar. (Lucas)
- De onde vem a taxa de 0,96%? Taxa de referência de investimento conservador, configurável; fica gravada em cada simulação. (Lucas)
- O Perdidinho usa inteligência artificial? Não. São regras que nós escrevemos, por isso é previsível, testado e roda sem internet. (Pedro Henrique)
- Os dados ficam no celular? Ficam no banco da API. No celular ficam só o token e as preferências do Perdidinho. (Pedro Henrique)
- Funciona no iPhone? Hoje só Android. A API é independente, então um app iOS ou web poderia usar a mesma API. (Lucas)`);

  await pres.writeFile({ fileName: OUT });
  await applyTheme(OUT, THEME);
  console.log("ok", OUT);
})().catch(e => { console.error(e); process.exit(1); });
