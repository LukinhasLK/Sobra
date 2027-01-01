# Sobra — Proposta de redesign (v2)

> Documento de design para a equipe. Base: referências do Mobbin (apps iOS de finanças) +
> telas atuais em `docs/telas/`. Nada de funcionalidade sai; ViewModels, repositórios e rotas
> continuam iguais. Muda só **visual, layout e UX**.

Referências do Mobbin usadas (arquivos em `scratchpad/mobbin/`, prefixo `mcp-Mobbin-blob-`):

| Apelido | App | Arquivo | O que pegamos |
|---|---|---|---|
| **R1** | Buddy | `…-h9894v.jpg`, `…-tsgpdp.jpg` | Arco/gauge "left to spend" com valor no centro + seletor "‹ October 2026 ›" |
| **R2** | Buddy | `…-z5wh0t.jpg` | Card "Daily budget" (valor por dia + dias restantes) e "Budget breakdown" com bolinhas coloridas |
| **R3** | Lightyear | `…-yhovar.jpg` | Barra de navegação flutuante em pílula; lista agrupada (Pending / Today / This week) |
| **R4** | Wealthsimple | `…-253pbq.jpg` | Transações agrupadas por dia ("SEPTEMBER 26, 2026"), ícone colorido, valor à direita |
| **R5** | Buddy | `…-ofl2gg.jpg` | Nova transação: valor grande no topo, chips Expense/Income/Transfer, teclado próprio |
| **R6** | Lightyear | `…-bji4fy.jpg` | Valor gigante centralizado com −/+ e teclado numérico limpo, CTA largo no rodapé |
| **R7** | N26 | `…-6szvix.jpg` | Detalhe de meta: ilustração grande, valor, botões redondos (Add / Send / Manage) |
| **R8** | Apple Books | `…-4iaols.jpg` | Meta com arco de progresso e CTA escuro "Keep reading" |
| **R9** | Aave | `…-lpmpsm.jpg` | Arco de taxa ("6.00% Your Savings Rate") + card "Simulate My Future" |
| **R10** | Neo Financial | `…-u8w98w.jpg`, `…-d8syyk.jpg` | Insights com abas de texto sublinhadas; categoria com ícone quadrado + lista |
| **R11** | Copilot | `…-mr52q4.jpg`, `…-ia1utm.jpg` | Gasto mensal com barras por mês; tags de categoria em pílula |
| **R12** | Wealthsimple | `…-9dfbw6.jpg`, `…-9k3krv.jpg` | Home em tiles "Spend / Invest"; lista "What are you investing for?" com ícone de linha |
| **R13** | Lloyds | `…-nx1vvl.jpg` | Segmented control preto/branco (Assets / Liabilities), linhas com barra fina |
| **R14** | N26 | `…-2v7vzr.jpg`, `…-u7lh95.jpg` | Cards grandes arredondados, "Monthly budget" simples com campo único |
| **R15** | Wealthfront | `…-yr09dp.jpg`, `…-fexadp.jpg` | Gráfico de projeção em área, toast escuro de confirmação |
| **R16** | Aave | `…-ummqac.jpg` | Activity: círculos 40 de ícone, seção por período, valores +/− |
| **R17** | talabat | `…-r4cunn.jpg` | Valor grande + chips de valor rápido ("QAR 100 / 150 / 200") |
| **R18** | Venmo | `…-aie5fv.jpg` | Formulário de despesa com linhas de valor à direita, CTA pílula |

---

## 1. Princípios

1. **Um número por tela.** Cada tela tem um herói: um valor grande (40–48sp, W800) que responde
   a pergunta principal ("quanto sobra?", "quanto gastei?", "quanto falta?"). O resto é apoio. (R1, R6, R7)
2. **O Teal é o palco, não o papel de parede.** Teal cheio só no hero da Home, no CTA principal e na aba
   ativa. Resto da tela é `Background` + cards `Surface`. Manter o card teal "Disponível" como assinatura.
3. **Agrupar por tempo, identificar por cor.** Listas sempre agrupadas por dia/período com cabeçalho
   em caixa alta discreta; cada item com círculo da cor da categoria (alpha 21/255) — nada de caixa de borda
   em cada linha. (R4, R16)
4. **Menos bordas, mais respiro.** Trocar a borda 1dp de toda linha por listas dentro de um único
   `SectionCard` com divisórias internas. Espaçamento de seção 24–32dp.
5. **Ação ao alcance do polegar.** Navegação flutuante em pílula (R3), CTAs no rodapé, teclado
   numérico próprio para valores (R5/R6), ações redondas no detalhe de meta (R7).
6. **Progresso visível em arco.** Arcos (gauge 240°) para "quanto da renda já foi", progresso de meta e
   taxa de rendimento — mesma linguagem visual em Home, Objetivos e Simular. (R1, R8, R9)
7. **Perdidinho como companheiro, não como obstáculo.** Ele fica acima da barra flutuante, nunca cobre
   valores; reage aos estados (vazio, sucesso, erro) com as fantasias que já existem.

### 1.1 Tokens (somente valores; cores continuam as de `Color.kt`)

**Espaçamento** (`Dimens.kt` — manter os `SpaceN` existentes e adicionar aliases semânticos):

| Token | Valor | Uso |
|---|---|---|
| `Spacing.xxs` | 4dp | ícone↔texto colado |
| `Spacing.xs` | 8dp | gap interno de chips |
| `Spacing.sm` | 12dp | gap entre linhas/cards de uma lista |
| `Spacing.md` | 16dp | padding interno de card, padding de linha |
| `Spacing.lg` | 24dp | margem de tela (= `ScreenMargin`), padding de hero |
| `Spacing.xl` | 32dp | entre seções |
| `Spacing.xxl` | 40dp | topo de telas de estado/herói |
| `BottomBarReserve` | 112dp | espaço no fim das listas (barra flutuante 64 + margem 16 + folga) |

**Raios**: `RadiusSm 12` (ícone quadrado, thumbnails), `RadiusMd 16` (inputs/linhas soltas),
`RadiusLg 24` (cards — padrão único para cards), `RadiusXl 32` (hero, bottom sheet, modal),
`RadiusFull` (pílulas, botões, barra). Manter `Radius25/27/28` só como alias até as telas migrarem.

**Elevação** (via `Modifier.figmaShadow` existente, sempre sombra suave, nunca Material elevation):

| Token | Sombra | Uso |
|---|---|---|
| `Elevation.none` | — | cards comuns (usam borda `Border` 1dp) |
| `Elevation.card` | y 2, blur 12, `TextPrimary` 6% | SectionCard destacado, tiles da Home |
| `Elevation.floating` | y 8, blur 24, `TextPrimary` 12% | FloatingBottomBar, FAB, toast |
| `Elevation.hero` | y 12, blur 32, `TealShadow` | card teal "Disponível" |

(As alphas 6%/12% vêm de `TextPrimary.copy(alpha=…)` — não são cores novas.)

**Tipografia** (`Type.kt`, adicionar em `SobraType`, tudo Manrope):

| Token | Tamanho / peso / linha / tracking | Uso |
|---|---|---|
| `DisplayXL` | 44 / W800 / 48 / −1.0 | valor herói (Disponível, Nova despesa) |
| `DisplayL` | 34 / W800 / 40 / −0.8 | valor herói secundário (Gastos do mês, detalhe de meta) |
| `TitleL` | 24 / W800 / 30 / −0.5 | título de tela (substitui `ScreenTitle` 22) |
| `TitleM` | 18 / W700 / 24 / −0.2 | título de seção/card |
| `BodyL` | 16 / W500 / 22 | texto de linha principal |
| `Body` | 14 / W500 / 20 | corpo, descrições |
| `Caption` | 12 / W600 / 16 / +0.2 | labels, subtítulos de linha |
| `Overline` | 11 / W700 / 14 / +0.8, CAIXA ALTA | cabeçalho de dia ("HOJE", "26 DE SETEMBRO") |
| `AmountRow` | 16 / W700 / 22, `fontFeatureSettings="tnum"` | valores à direita em listas |

Todos os valores monetários usam `tnum` (algarismos tabulares) para alinhar colunas.

---

## 2. Componentes compartilhados (novos / alterados)

Todos em `ui/components/`. "Substitui" = o componente antigo passa a delegar para o novo ou é removido
quando nenhuma tela o usar mais (o pacote A decide; B e C só consomem).

| # | Componente | Arquivo | Propósito | Substitui / altera |
|---|---|---|---|---|
| C1 | `FloatingBottomBar` | `BottomNav.kt` (reescrito) | Barra em pílula flutuante (R3) | `BottomNav` |
| C2 | `MonthSwitcher` | `MonthSwitcher.kt` (novo) | "‹ Outubro 2026 ›" (R1) | `MonthStrip` (expenses) e `MonthSelector` (summary) passam a usar |
| C3 | `AmountHero` | `AmountHero.kt` (novo) | Card teal com valor + arco gauge (R1) | `AvailableCard` privado da Home; `AmountCard.kt` vira variante `flat` |
| C4 | `ArcGauge` | `Indicators.kt` | Arco 240° genérico | complementa `ProgressRing` (que passa a desenhar arco) |
| C5 | `DailyBudgetCard` | `AmountHero.kt` | "R$ X por dia nos próximos N dias" (R2) | novo |
| C6 | `CategoryIconCircle` | `Rows.kt` | Círculo 40 com ícone da categoria | `IconBox` (passa a aceitar `shape = Circle`) |
| C7 | `TransactionRow` | `Rows.kt` | Linha sem borda: ícone, título, subtítulo, valor à direita (R4/R16) | `ExpenseRow`, `ContributionRow` delegam |
| C8 | `DaySectionHeader` | `Rows.kt` | Overline "HOJE · R$ 84,90" | novo |
| C9 | `SectionCard` | `Surfaces.kt` | Card branco que agrupa linhas com divisórias internas | novo (usa `sobraCard`) |
| C10 | `SectionHeader` | `Headers.kt` | Título de seção + ação "Ver todos" | substitui os `Text(SectionTitle)` soltos |
| C11 | `AmountKeypad` | `AmountKeypad.kt` (novo) | Teclado 3×4 próprio (R5/R6) | novo |
| C12 | `AmountDisplay` | `AmountKeypad.kt` | Valor gigante centralizado, cursor, "R$" menor | usado junto de C11 |
| C13 | `RoundActionButton` | `Buttons.kt` | Botão redondo 56 + label (R7) | novo |
| C14 | `CategoryBreakdownRow` | `Rows.kt` | Nome + valor + barra fina 6dp + % (R2/R13) | `CategoryRow` delega |
| C15 | `SegmentedTabs` | `Chips.kt` | Segmented control pílula (R13) | novo; `ChipGroup` continua para filtros |
| C16 | `StatTile` | `AmountCard.kt` | Tile pequeno label+valor+ícone (R12) | `AmountTile` privado da Home/Summary |
| C17 | `QuickAmountChips` | `Chips.kt` | "+R$ 50 / +R$ 100 / +R$ 200" (R17) | novo |
| C18 | `SobraToast` | `Surfaces.kt` | Toast escuro (TextPrimary) no topo da barra (R15) | novo; pode substituir Toasts do Android |
| C19 | `TopBar` | `Headers.kt` | Header unificado: voltar 40 (Soft) · título centrado `TitleM` · ação | `BackHeader`, `ChevronTitleHeader` delegam |
| C20 | `SobraScreen` | `Layout.kt` | Passa a desenhar a barra flutuante **sobre** o conteúdo (Box), não abaixo | alterado |

### 2.1 Esboço das APIs

```kotlin
// C1 — BottomNav.kt
@Composable fun FloatingBottomBar(
    selected: BottomTab, onSelect: (BottomTab) -> Unit, modifier: Modifier = Modifier,
)
// Pílula Surface, altura 64, margem h 16 / bottom 12 + navigationBarsPadding,
// raio Full, Elevation.floating, borda Border 1dp. 5 itens com peso igual.
// Item ativo: pílula TealLight 48×40 atrás do ícone 24 (TealDark) + label 11/W700 TealDark.
// Inativo: só ícone TextSecondary + label 11/W500. Animar fundo com animateColorAsState 200ms.
// Manter enum BottomTab e a função BottomNav como @Deprecated alias que chama FloatingBottomBar.

// C2 — MonthSwitcher.kt
@Composable fun MonthSwitcher(
    month: YearMonth, onPrevious: () -> Unit, onNext: () -> Unit,
    modifier: Modifier = Modifier, canGoNext: Boolean = true, canGoPrevious: Boolean = true,
    onLabelClick: (() -> Unit)? = null,   // abre seletor de mês (opcional)
)
// Pílula Surface altura 48, raio Full, borda Border; setas CircleIconButton 40 (chevron 16);
// label "Outubro 2026" TitleM centrado. Seta desabilitada = alpha 0.3.

// C3/C4/C5 — AmountHero.kt
@Composable fun AmountHero(
    label: String, amount: String, fraction: Float,          // fração já gasta 0..1
    caption: String, modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,              // ex.: mini-Perdidinho/olho esconder
)
// Card TealDark (fundo), raio 32, padding 24, Elevation.hero. Topo: label 14/W600 TealLight.
// Centro: ArcGauge 200×120 (sweep 240°, stroke 12, trilha OnTeal 20%, progresso OnTeal, ponta redonda)
// com amount em DisplayXL OnTeal no centro do arco e caption (Caption, TealLight) abaixo.
@Composable fun ArcGauge(
    fraction: Float, modifier: Modifier = Modifier, trackColor: Color, progressColor: Color,
    strokeWidth: Dp = 12.dp, sweepDegrees: Float = 240f, content: @Composable BoxScope.() -> Unit = {},
)
@Composable fun DailyBudgetCard(perDay: String, daysLeft: Int, modifier: Modifier = Modifier)
// SectionCard: ícone calendário num quadrado 44 TealLight raio 12 com o dia atual (TitleM TealDark);
// à direita "R$ 57,33" DisplayL-ish 28/W800 + Caption "por dia nos próximos 12 dias".

// C6–C9, C14 — Rows.kt / Surfaces.kt
@Composable fun CategoryIconCircle(@DrawableRes icon: Int, color: Color, size: Dp = 40.dp)
@Composable fun TransactionRow(
    title: String, subtitle: String?, amount: String, @DrawableRes icon: Int, color: Color,
    modifier: Modifier = Modifier, amountColor: Color = SobraColors.TextPrimary,
    badge: String? = null,               // "2/6" parcela, "Fixa", "A receber"
    onClick: (() -> Unit)? = null,
)
// Altura mín 64, padding h 16 v 12, ícone 40, gap 12; título BodyL 1 linha ellipsis,
// subtitle Caption TextSecondary; amount AmountRow à direita. Sem borda própria.
@Composable fun DaySectionHeader(label: String, total: String? = null, modifier: Modifier = Modifier)
// Overline TextSecondary, padding top 24 bottom 8; total à direita em Caption.
@Composable fun SectionCard(modifier: Modifier = Modifier, contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable ColumnScope.() -> Unit)
// Surface, raio 24, borda Border 1dp. Filhos separados por SobraDivider com inset start 68dp.
@Composable fun CategoryBreakdownRow(name: String, amount: String, fraction: Float, color: Color,
    @DrawableRes icon: Int, limitText: String? = null, overLimit: Boolean = false)
// Linha 1: ícone 36 · nome BodyL · valor AmountRow. Linha 2 (indent 48): barra 6dp raio Full
// (trilha Soft, cor da categoria; Red se overLimit) + limitText Caption.

// C10/C19 — Headers.kt
@Composable fun SectionHeader(title: String, actionText: String? = null, onAction: (() -> Unit)? = null)
@Composable fun TopBar(title: String?, onBack: (() -> Unit)?, modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null, closeIcon: Boolean = false)
// Altura 56, padding h 16. Botão voltar/fechar: círculo 40 Soft, ícone 20.

// C11/C12 — AmountKeypad.kt
@Composable fun AmountDisplay(valueCents: Long, modifier: Modifier = Modifier, caption: String? = null,
    color: Color = SobraColors.TextPrimary)
// "R$" 24/W700 TextSecondary alinhado ao topo + número DisplayXL; caption Caption abaixo.
@Composable fun AmountKeypad(onDigit: (Int) -> Unit, onBackspace: () -> Unit,
    modifier: Modifier = Modifier, onDoubleZero: (() -> Unit)? = null)
// Grade 3×4 (1-9, "00", 0, ⌫). Tecla: altura 56, texto 24/W600, sem fundo; ripple circular.
// Entrada em centavos (digitar 1,2,3,4 → R$ 12,34). Haptic leve por tecla.

// C13 — Buttons.kt
@Composable fun RoundActionButton(@DrawableRes icon: Int, label: String, onClick: () -> Unit,
    modifier: Modifier = Modifier, filled: Boolean = true)
// Círculo 56: filled = Teal + ícone OnTeal; outline = TealLight + ícone TealDark. Label Caption abaixo, gap 8.

// C15/C17 — Chips.kt
@Composable fun <T> SegmentedTabs(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit)
// Trilha Soft altura 44 raio Full, segmento ativo Surface + Elevation.card, texto 14/W700.
@Composable fun QuickAmountChips(amounts: List<BigDecimal>, onPick: (BigDecimal) -> Unit)

// C16 — AmountCard.kt
@Composable fun StatTile(label: String, value: String, @DrawableRes icon: Int, tint: Color,
    modifier: Modifier = Modifier, onClick: (() -> Unit)? = null)
// Surface raio 24 padding 16; ícone círculo 32 (tint 21/255 de fundo); label Caption; valor 18/W800.

// C18 — Surfaces.kt
@Composable fun SobraToast(message: String, visible: Boolean, modifier: Modifier = Modifier)
// Fundo TextPrimary, texto Surface Body, raio 16, padding 16, Elevation.floating, anima slide+fade.
```

**C20 — `SobraScreen`**: com `bottomTab != null`, o conteúdo ocupa a tela inteira e a
`FloatingBottomBar` fica `align(BottomCenter)` por cima. Expor `LocalBottomBarReserve` (112dp) para as
telas usarem no `contentPadding` final. FAB passa a ficar **acima** da barra (bottom = 64+12+16 = 92dp).
O Perdidinho flutuante (desenhado no NavHost) deve usar o mesmo reserve para não colidir.

---

## 3. Especificação por tela

Convenções: margem lateral `Spacing.lg` (24). "Fica" = o que não muda. Textos de `strings.xml`
existentes são reaproveitados; textos novos listados em cada tela (pt-BR).

### 3.1 `onboarding/`

**SplashScreen** — Fica: fundo Teal, logo, Perdidinho. Muda: Perdidinho 120dp centrado com animação de
"pouso" já existente (`PerdidinhoMotion`), wordmark "Sobra" 34/W800 OnTeal abaixo (gap 16), tagline
Body TealLight "Dinheiro que sobra, vida que rende". Sem cards. Inspiração: simplicidade de R8.

**OnboardingPage (3 páginas)** — Layout: TopBar só com "Pular" (TextLink, direita) → ilustração em
card `Soft` raio 32, altura 360, ocupando a largura (Perdidinho com a fantasia da página) → 32 →
título `TitleL` (AuthTitle mantém texto) → 12 → corpo `Body` TextSecondary → `weight(1f)` →
PageDots (ativo = pílula 24×8 Teal, inativo 8×8 Border) → 24 → PrimaryButton "Continuar"/"Começar".
Inspiração: R14 (cards grandes, muito respiro). Fica: textos, 3 páginas, navegação.

### 3.2 `auth/`

**Login / Cadastro / Recuperar senha** (`AuthScreens.kt`, `AuthForm`) —
Layout: TopBar (voltar quando aplicável) → 8 → mini-Perdidinho 56 à esquerda →
16 → `TitleL` + `Body` subtítulo → 32 → campos `SoftField` (altura 56, raio 16, label `Caption` acima do
campo, não dentro) gap 16 → link "Esqueci minha senha" alinhado à direita → rodapé fixo (`FooterActions`):
PrimaryButton + linha "Não tem conta? **Criar conta**". Erro: texto `Caption` Red abaixo do campo + borda
Red 1dp (fica a lógica atual). Inspiração: R18/R14 (forma limpa, CTA pílula no rodapé).

### 3.3 `setup/`

Barra de progresso `StepProgress` vira 3 segmentos de 4dp (Teal/Border) no topo, abaixo da TopBar.

**IncomeScreen (Renda)** — Usa `AmountDisplay` + `AmountKeypad` (R6/R5): título `TitleL` "Qual sua renda
mensal?" → 40 → `AmountDisplay` centrado → 12 → `QuickAmountChips` (R$ 1.500 / 3.000 / 5.000) →
`weight(1f)` → `AmountKeypad` → 16 → PrimaryButton "Continuar". O teclado do sistema não abre.

**CurrentCardScreen (Cartão atual)** — Lista `SectionCard` com `CardChoiceList` em linhas de 64 (miniatura
`CreditCardArt` 48×30 raio 6 à esquerda, nome BodyL, check Teal à direita). "Pular" no TopBar.

**CategoriesScreen** — Grid 2 colunas de tiles (altura 96, raio 24, Surface, borda Border; selecionado:
fundo TealLight + borda Teal 2dp + check 20 no canto). Cada tile: `CategoryIconCircle` 40 + nome BodyL +
limite Caption ("Sem limite" ou "R$ 800"). Toque longo/ícone de lápis abre `CategoryAmountDialog` (fica).
Inspiração: R11 (tags de categoria) e R12.

### 3.4 `home/` (pacote A)

**HomeScreen** — A assinatura fica (card teal Disponível), ganha o arco. Topo→baixo:

1. **Header** (altura 64): avatar 40 + coluna ("Olá, Lucas 👋" `TitleM`; data "Sexta, 1 de janeiro" `Caption`
   TextSecondary) · sino `CircleIconButton` 40 com ponto Red 8dp se houver contas atrasadas.
2. `SummaryCard` (dia 1–5) — fica, estilizado como `SectionCard` TealLight raio 24, ícone Perdidinho 32.
3. **`AmountHero`** (16 top): label "Disponível", valor `DisplayXL`, `ArcGauge` com fração gasta,
   caption "67% da renda já foi gasto". Inspiração R1 (Buddy). **Fica o TealDark e o texto.**
4. **Linha de StatTiles** (12 top, 2 colunas gap 12): "Renda" (trending_up, Teal) e "Gastos"
   (arrow_up_right, Red). Saem de cima do hero para baixo: o herói vem primeiro (princípio 1). R12.
5. **`DailyBudgetCard`** (12 top) — `available / diasRestantesDoMês` (incluindo hoje), calculado na UI
   (`LocalDate.now().lengthOfMonth() - dayOfMonth + 1`). Se disponível ≤ 0, mostra "Você já usou a renda
   deste mês" em Red. R2. Texto novo: `rd_a_home_daily_budget` = "%1$s por dia nos próximos %2$d dias".
6. `ForecastCard` — vira linha dentro de um `SectionCard` com ícone `CategoryIconCircle` (Amber se
   acima do previsto, Teal se ok).
7. `BudgetAlertsCard` — `SectionHeader` "Limites do mês" + `SectionCard` com `CategoryBreakdownRow`
   (só as categorias com limite, Red se ≥100%).
8. `UpcomingBillsCard` — `SectionHeader` "Próximas contas" / "Ver todas" + `SectionCard` com `BillRow`
   (estilo TransactionRow). Estado sem contas: convite em linha com `RoundActionButton` outline "+".
9. **Objetivos**: `SectionHeader` "Seus objetivos" / "Ver todos" → carrossel `LazyRow` contentPadding 24,
   gap 12; card 160×176 raio 24: `ArcGauge` 64 com % no centro (R8), nome BodyL 2 linhas, "R$ 2.800 de
   R$ 5.000" Caption. Último item: card tracejado "Novo objetivo".
10. **Gastos por categoria**: `SectionHeader` + **um** `SectionCard` com `CategoryBreakdownRow` por
    categoria (não mais 6 cards com borda). R2 "Budget breakdown".
11. Reserve final `BottomBarReserve`.

**Perdidinho** continua flutuante (NavHost) — ajustar o offset para o novo reserve.

### 3.5 `states/` (pacote A)

**HomeSkeletonScreen** — espelha a nova Home: header, bloco hero 240 raio 32 (shimmer sobre Soft),
2 tiles 96, card 80, 3 linhas de lista 64. Mantém `rememberShimmerBrush`.

**ErrorScreen** — Perdidinho 120 com humor "triste" centrado (no lugar do círculo ErrorBg), `TitleL`,
`Body`, PrimaryButton "Tentar de novo" no rodapé. **SessionExpiredScreen** — idem, Perdidinho "sonolento".

**ConfirmationModal/Dialog** — vira **bottom sheet** raio 32 no topo, handle 36×4 Border; Perdidinho
comemorando 96 + confete existente; `TitleL` "Gasto salvo!"; resumo (TransactionRow do item salvo);
PrimaryButton "Ok". Inspiração R15 (confirmação leve).

### 3.6 `expenses/` (pacote B)

**ExpensesScreen** — Topo→baixo:
1. Header: título "Gastos" `TitleL` · à direita `SelectChip` "Contas" (calendário) — fica.
2. `MonthSwitcher` (16 top) substitui a faixa de meses `MonthStrip` (manter `monthsAhead` para limitar
   `canGoNext`). R1.
3. **Resumo do mês** (16 top): **sem card teal** (o teal fica exclusivo da Home). Centrado: Caption
   "Total em outubro" → `DisplayL` valor → Caption "23 gastos · R$ 120 voltaram" (R11/R3).
4. Toolbar (chips "A receber R$ X", "Exportar") — fica, em `LazyRow` de chips altura 36.
5. Lista: `LazyColumn` agrupada por dia (`groupByDay` existente) — `DaySectionHeader` "HOJE", "ONTEM",
   "26 DE SETEMBRO" + total do dia → `SectionCard` com `TransactionRow` por gasto (ícone categoria,
   título, subtítulo "Alimentação · Pix", badge "2/6" para parcelas, valor "−R$ 45,90"). R4, R16.
6. FAB "+" (56, Teal, Elevation.floating) acima da barra flutuante.
Estado vazio: Perdidinho 96 + `TitleM` "Nenhum gasto em outubro" + CompactButton "Adicionar gasto".

**NewExpenseScreen / edição** — Inspiração R5 (Buddy) + R6:
1. `TopBar` com fechar (×) e título "Novo gasto"/"Editar gasto"; na edição, ícone lixeira à direita
   (substitui `DeleteExpenseButton` no rodapé; abre o mesmo diálogo).
2. `AmountDisplay` centrado (32 top), tocável; quando focado mostra `AmountKeypad` no fundo.
3. Campo descrição (`SoftField`, teclado do sistema) — ao focar, o keypad some.
4. Linhas em `SectionCard` estilo R18/R5: "Categoria" (chips roláveis `CategoryChip` em `LazyRow`),
   "Data" (`DateChips` Hoje/Ontem/Outra → `ExpenseDatePickerDialog`), extras de `ExpenseFormExtrasSection`
   (parcelar, a receber — ficam, como `SwitchRow`).
5. Rodapé: PrimaryButton "Salvar". "Cancelar" sai do rodapé (o × faz isso).

**Diálogos** (`ReceivableDialog`, `InstallmentDialog`, `ActionErrorDialog`) — viram bottom sheet raio 32
usando o mesmo `PickerDialog`; conteúdo em `SectionCard`. Lógica intacta.

### 3.7 `goals/` (pacote B)

**GoalsScreen** — Header "Objetivos" `TitleL` + `CircleIconButton` "+" → **resumo** (`GoalsSummary`):
`SectionCard` com `ArcGauge` 96 (total guardado / total das metas) à esquerda e à direita "R$ 8.400
guardados" `TitleM` + "de R$ 20.000 em 4 objetivos" Caption (R9). → `SectionHeader` "Em andamento" →
lista de `GoalCard` (reestilizar em B via parâmetros existentes ou wrapper local): linha 80 com ícone
quadrado 48 TealLight raio 12, nome BodyL, "R$ 2.800 de R$ 5.000 · até dez/2027" Caption, barra 6dp Teal,
% à direita AmountRow. Concluídos em seção própria "Concluídos" com check Green.
Estado vazio (`goals/empty`): Perdidinho com fantasia + `TitleM` + lista de sugestões estilo R12
("Reserva de emergência", "Viagem", "Notebook", "Estudos") — linhas com ícone de linha 24 e chevron;
toque abre NewGoal pré-preenchido (se o ViewModel já suportar sugestão — `SuggestionCard` existe).

**NewGoalScreen** — TopBar fechar + "Novo objetivo" → escolha de ícone (grid 4×2 de quadrados 64
raio 16, selecionado borda Teal 2dp) → nome (SoftField) → valor alvo com `AmountDisplay` compacto
(34sp) + `AmountKeypad` ao focar → prazo (chips "6 meses / 1 ano / 2 anos / Escolher") →
`SuggestionCard` (aporte mensal sugerido) como `SectionCard` TealLight → rodapé PrimaryButton.

**GoalDetailScreen** — Inspiração R7 (N26) + R8:
1. `TopBar` voltar · "Editar" TextLink.
2. Ilustração: ícone da meta 48 dentro de `ArcGauge` 200 (stroke 14, trilha Soft, progresso Teal),
   % `TitleM` TealDark abaixo do ícone.
3. Nome `TitleL` centrado, valor guardado `DisplayL`, "de R$ 5.000" `Body` TextSecondary.
4. `GoalRemainingText` + `ForecastCallout` como chip TealLight "Faltam R$ 2.200 · previsão mar/2027".
5. Linha de `RoundActionButton` (gap 32, centrados): "Guardar" (filled, abre `AddContributionDialog`),
   "Retirar" (outline, mesmo diálogo em modo retirada se existir; senão omitir), "Editar" (outline).
6. `SectionHeader` "Histórico" + `SectionCard` com `ContributionRow`→`TransactionRow` (+R$ verde / −R$).
7. Sem rodapé fixo (o botão principal virou o round button "Guardar").

### 3.8 `simulate/` (pacote B)

**SimulateScreen** — Header "Simular" + `CircleIconButton` "Salvas" (bookmark). Inspiração R9/R6:
1. `SegmentedTabs` de tipo, se existir no VM (poupança/CDB/Tesouro); senão `ChipGroup` atual.
2. "Quanto por mês?" — `AmountDisplay` 34sp centrado + `QuickAmountChips`.
3. `TermControl` — slider com trilha Soft 6dp, thumb 24 Teal, label "24 meses" TitleM acima.
4. `RateCard` — `SectionCard` com `ArcGauge` 72 mostrando a taxa ("10,65% a.a.") (R9).
5. `PreviewCard` — linha "Você teria ≈ R$ 14.320" `TitleM` TealDark.
6. Rodapé PrimaryButton "Simular".

**SimulationResultScreen** — TopBar voltar · "Resultado". Herói centrado: Caption "Em 24 meses você
terá" + `DisplayL` TealDark. `SimulationChart` estilo R15 (área preenchida Teal 20% + linha Teal 2dp;
série "sem rendimento" `ChartNoYield` tracejada) altura 200, dentro de `SectionCard`. Legenda em chips.
`BreakdownLine` em `SectionCard` (Investido / Rendimento / Impostos) com AmountRow. Rodapé: PrimaryButton
"Salvar simulação" + SecondaryButton "Refazer".

**SavedSimulationsScreen** — TopBar · lista de `SavedSimulationCard` como `TransactionRow` em
`SectionCard`: ícone gráfico, "R$ 500/mês · 24 meses", subtítulo taxa, valor final à direita.
Vazio: Perdidinho + texto.

### 3.9 `bills/` (pacote B)

**BillsScreen** — TopBar voltar · "Contas do mês" · "+" → `BillsSummary` vira 3 `StatTile` em linha
(Pagas / A pagar / Atrasadas, tint Green/Amber/Red) → `SegmentedTabs` "Pendentes | Pagas" (filtragem na
UI sobre a lista existente) → lista agrupada por vencimento com `DaySectionHeader` ("ATRASADAS",
"ESTA SEMANA", "DEPOIS") + `SectionCard` de `BillRow`. Vazio: `EmptyBills` com Perdidinho e CTA.
Inspiração R3 (Pending/Today/This week) + R16.

**BillFormScreen** — mesma estrutura do NewExpense: `AmountDisplay` + keypad, descrição, categoria em
chips, "Vence todo dia" com stepper/`SoftField` numérico 1–31, `DeactivateBillButton` vira ícone na TopBar.

### 3.10 `summary/` (pacote B)

**MonthSummaryScreen** — TopBar voltar · "Resumo" → `MonthSwitcher` (substitui `MonthSelector`,
limitado a `selectableMonths`) → `HeroCard`: `SectionCard` Surface (não teal) com Caption "Sobrou em
novembro" + `DisplayL` (Green se positivo, Red se negativo) + `ArcGauge` 120 do % gasto (R1) →
2 `StatTile` (Renda / Gastos) → `PerdidinhoCard` (balão + Perdidinho 64, fundo TealLight raio 24) →
`ComparisonCard` "vs. outubro" com seta ▲/▼ e % → `TopCategoriesCard` com `CategoryBreakdownRow` →
`GoalsCard` com `TransactionRow` por meta (+R$ guardado). Inspiração R2, R10, R11.

### 3.11 `profile/` (pacote C)

**ProfileScreen** — Topo centrado: avatar 88 (anel Teal 3dp) + nome `TitleL` + e-mail Caption +
chip TealLight "Nível 4 · Perdidinho Explorador" (dados existentes de nível). → linha de 3 `StatTile`
compactos (Renda · Objetivos · Conquistas). → `SettingsCard` vira `SectionCard`s agrupados com
`SectionHeader` em Overline: "FINANÇAS" (Renda, Categorias, Contas do mês, Cartão ideal, Onde investir),
"PERDIDINHO" (Conquistas, Estilo/fantasias, Dicas on/off com `SobraSwitch`), "CONTA" (Exportar, Sair
em Red, Excluir conta em Red). Linhas 56: ícone 20 em quadrado 36 Soft raio 12, texto BodyL, chevron.
Inspiração R12/R14.

**AchievementsScreen** — TopBar · header com Perdidinho 80 + barra de nível (fica `AchievementsHeader`)
→ grid 2 colunas de `AchievementCard` (altura 140, raio 24; desbloqueado: emoji 36 + nome + data;
bloqueado: emoji em grayscale alpha 0.4 + `hintRes` Caption).

**DeleteAccountDialog** — bottom sheet raio 32, Perdidinho triste 72, texto, `DestructiveButton` +
SecondaryButton. Lógica fica.

### 3.12 `cards/` (pacote C) — **CardAdvisorScreen**

TopBar voltar · "Cartão ideal" → `CurrentCardSection`: `CreditCardArt` grande (largura total − 48,
proporção 1.586) com leve inclinação 0 e sombra `Elevation.floating` → `SegmentedTabs` substitui
`CardTabs` ("Recomendado | Todos") → `Result`: card recomendado com `CreditCardArt` 120×76 + nome
`TitleM` + chip Green "Economia de R$ 320/ano" → `InfoCard` em `SectionCard` com `InfoRow`
(label Caption à esquerda, valor AmountRow à direita, divisórias) → alternativas como `TransactionRow`
com miniatura do cartão no lugar do ícone. Inspiração R13 (segmented + linhas com barra) e R4.

### 3.13 `invest/` (pacote C) — **InvestScreen**

TopBar · "Onde investir" → herói: Caption "Se você investir" + `AmountDisplay` 34sp editável
(keypad ao tocar) + `QuickAmountChips` → `RatesCard` como `SectionCard` com linhas
(Poupança / CDB 100% CDI / Tesouro Selic), cada uma com `CategoryIconCircle` (Amber/Blue/Green),
taxa à direita e barra proporcional ao rendimento (R13) → `ProjectionCard` com gráfico de área estilo R15
("em 12 meses: R$ X") → `InfoCard` TealLight raio 24 com ícone info. Inspiração R12 ("What are you
investing for?"), R15.

### 3.14 Perdidinho UI polish (pacote C) — `ui/perdidinho/`

- `PerdidinhoBubble`: balão Surface raio 20 (cauda 10dp) com `Elevation.card`, texto `Body`, máx. 240dp.
- `PerdidinhoFloating`: respeitar `LocalBottomBarReserve` (pousa 16dp acima da barra flutuante, à direita).
- `PerdidinhoTipsSheet` / `PerdidinhoStyleSheet` / `PerdidinhoHub`: bottom sheets raio 32 com handle,
  títulos `TitleL`, listas em `SectionCard`, fantasias em grid 3 colunas (tile 100 raio 24, selecionado
  borda Teal 2dp).
- Nada muda em `PerdidinhoFigure`, `PerdidinhoSkinArt`, `PerdidinhoLook` (forma: cubo teal, olhos pílula
  brancos) — só tamanho/posição nos containers.

---

## 4. Pacotes de implementação (sem sobreposição de arquivos)

Ordem: **A primeiro**; B e C em paralelo depois. B e C **só usam** componentes de A; se precisarem de
algo diferente, criam um `private` local no próprio arquivo de tela.

### Pacote A — Fundação + Home + Estados
Arquivos (exclusivos):
- `ui/theme/Dimens.kt`, `ui/theme/Type.kt`, `ui/theme/Theme.kt`, `ui/theme/ThemePreview.kt`
  (**`Color.kt` não muda** — exceto, se preciso, só novos aliases de alpha derivados de cores existentes)
- `ui/components/*` — todos: `AmountCard.kt`, `BillRow.kt`, `BottomNav.kt`, `Buttons.kt`,
  `CardChoiceList.kt`, `CategoryChart.kt`, `Chips.kt`, `CreditCardArt.kt`, `Fields.kt`, `Headers.kt`,
  `Indicators.kt`, `Layout.kt`, `LoadingScreen.kt`, `Pickers.kt`, `Rows.kt`, `Surfaces.kt`
  + novos `MonthSwitcher.kt`, `AmountHero.kt`, `AmountKeypad.kt`
- `navigation/SobraNavHost.kt` (ajuste do Perdidinho flutuante/reserve; rotas não mudam)
- `ui/screens/home/HomeScreen.kt`
- `ui/screens/states/StateScreens.kt`
- Strings: o app já tem vários `res/values/strings*.xml`. **Ninguém edita os existentes**; cada pacote cria
  o seu arquivo novo para textos novos: A → `res/values/strings_redesign_a.xml`, B → `strings_redesign_b.xml`,
  C → `strings_redesign_c.xml` (prefixo de chave `rd_a_`, `rd_b_`, `rd_c_` para evitar colisão).

Regras: manter assinaturas públicas antigas (`BottomNav`, `ExpenseRow`, `CategoryRow`, `ContributionRow`,
`BackHeader`, `ProgressRing`, `AmountCard`, `MoneyTextField`) funcionando — delegando ao novo visual —
para B e C compilarem sem tocar em A.

### Pacote B — Fluxos de dinheiro
- `ui/screens/expenses/ExpensesScreens.kt`, `ExpensesExtras.kt`, `MonthRange.kt`
- `res/values/strings_redesign_b.xml` (novo)
- `ui/screens/goals/GoalsScreens.kt`
- `ui/screens/simulate/SimulateScreens.kt`
- `ui/screens/bills/BillsScreens.kt`
- `ui/screens/summary/MonthSummaryScreen.kt` (não tocar em `MonthSummaryLogic.kt`/`MonthSummaryRepository.kt`)

### Pacote C — Entrada, perfil e extras
- `ui/screens/auth/AuthScreens.kt`
- `res/values/strings_redesign_c.xml` (novo)
- `ui/screens/onboarding/OnboardingPage.kt`, `SplashScreen.kt`
- `ui/screens/setup/SetupScreens.kt`
- `ui/screens/profile/ProfileScreen.kt`, `AchievementsScreen.kt`, `DeleteAccountDialog.kt`
- `ui/screens/cards/CardAdvisorScreen.kt`
- `ui/screens/invest/InvestScreen.kt`
- `ui/perdidinho/PerdidinhoBubble.kt`, `PerdidinhoHub.kt`, `PerdidinhoTipsSheet.kt`,
  `PerdidinhoStyleSheet.kt`, `PerdidinhoStage.kt`, `PerdidinhoFloating.kt`
  (`PerdidinhoFigure/SkinArt/Look/Motion/IdleLife/Confetti/TypingText/Motion.kt/StyleTexts` intocados)

**Fora de todos os pacotes (ninguém edita):** `ui/viewmodel/**`, `data/**`, `ui/model/**`, `ui/format/**`,
`Color.kt` (cores), testes de lógica existentes.

### Checklist de aceite (todos os pacotes)
- `./gradlew :app:compileDebugKotlin` e testes unitários passando.
- Nenhum `Color(0xFF…)` fora de `Color.kt`; nenhum tamanho de fonte fora de `Type.kt`/`manrope()`.
- Alvos de toque ≥ 48dp; texto branco só sobre `TealDark` (contraste AA).
- Previews atualizadas em cada arquivo alterado, para gerar as capturas do comparativo antigo × novo
  (`docs/telas/` = antigo; `docs/redesign/telas/` = novo, mesmos nomes de arquivo).

---

## 5. APIs implementadas no pacote A

Tudo em `com.unasp.sobra.ui.components` (tokens em `com.unasp.sobra.ui.theme`). Seguindo a convenção
do Compose (lint `ModifierParameter`), `modifier` é sempre o **primeiro parâmetro opcional** — em
algumas APIs isso mudou a ordem em relação ao esboço da seção 2.1; use argumentos nomeados para os
opcionais. Textos novos do pacote A: `res/values/strings_redesign_a.xml` (`rd_a_*`).

### Tokens
```kotlin
// Dimens.kt
Dimens.RadiusSm (12) / RadiusMd (16) / RadiusLg (24) / RadiusXl (32) / RadiusFull
Dimens.BottomBarReserve            // 112.dp (use LocalBottomBarReserve nas telas)
object Spacing { xxs 4, xs 8, sm 12, md 16, lg 24, xl 32, xxl 40 }
data class SobraElevation(offsetY: Dp, blur: Dp, color: Color)
object Elevation { none (= null), card, floating, hero }
fun Modifier.sobraElevation(elevation: SobraElevation?, cornerRadius: Dp): Modifier   // Surfaces.kt
// Type.kt — SobraType.DisplayXL, DisplayL, TitleL, TitleM, BodyL, Body, Caption, Overline, AmountRow,
//           Keypad (24/600), CurrencyPrefix (24/700). DisplayXL/DisplayL/AmountRow já têm "tnum".
fun TextStyle.tabular(): TextStyle   // algarismos tabulares
```

### Layout / navegação (C1, C20)
```kotlin
@Composable fun FloatingBottomBar(selected: BottomTab, onSelect: (BottomTab) -> Unit, modifier: Modifier = Modifier)
@Deprecated @Composable fun BottomNav(...)          // alias: desenha FloatingBottomBar
val FloatingBarHeight = 64.dp; val FloatingBarHorizontalMargin = 16.dp; val FloatingBarBottomMargin = 12.dp
val FloatingBarClearance: Dp                        // 92.dp acima da barra de gestos: FAB e Perdidinho ficam acima disto
@Composable fun SobraScreen(modifier = Modifier, bottomTab: BottomTab? = null, onTabSelected = {},
    floatingAction: (@Composable () -> Unit)? = null, drawBehindBar: Boolean = false, content: ColumnScope.() -> Unit)
val LocalBottomBarReserve: ProvidableCompositionLocal<Dp>
// drawBehindBar = true  → o conteúdo ocupa a tela toda e passa por baixo da barra flutuante;
//   LocalBottomBarReserve = 112.dp + altura da barra de gestos. A tela DEVE terminar a lista com
//   Spacer(Modifier.height(LocalBottomBarReserve.current)) ou contentPadding(bottom = ...).
// drawBehindBar = false (padrão, telas ainda não migradas) → o conteúdo termina acima da barra e
//   LocalBottomBarReserve = 0. Home e estados do pacote A já usam true; B e C devem passar true
//   ao migrar cada tela com aba.
```
O Perdidinho flutuante é posicionado no `SobraNavHost` (fora das telas) com `bottom = FloatingBarClearance`
+ `navigationBarsPadding()`. Por isso `LocalBottomBarReserve` vale 0 dentro dele: **o pacote C não deve
somar outro recuo** em `PerdidinhoFloating` — a posição já chega pronta pelo `modifier`.

### Superfícies e linhas (C6–C9, C14, C18)
```kotlin
@Composable fun SectionCard(modifier: Modifier = Modifier, contentPadding: PaddingValues = PaddingValues(0.dp),
    background: Color = SobraColors.Surface, borderColor: Color? = SobraColors.Border,
    elevation: SobraElevation? = Elevation.none, content: @Composable ColumnScope.() -> Unit)
@Composable fun SectionDivider(modifier: Modifier = Modifier, inset: Dp = SectionDividerInset /* 68.dp */)
@Composable fun <T> ColumnScope.SectionCardItems(items: List<T>, dividerInset: Dp = SectionDividerInset,
    itemContent: @Composable (T) -> Unit)            // põe SectionDivider entre os itens
@Composable fun SobraToast(message: String, visible: Boolean, modifier: Modifier = Modifier)
@Composable fun CategoryIconCircle(@DrawableRes icon: Int, color: Color, modifier: Modifier = Modifier, size: Dp = 40.dp)
@Composable fun IconBox(icon, background, tint, modifier = Modifier,
    shape: Shape = RoundedCornerShape(12.dp), size: Dp = 36.dp)   // + shape/size (antes fixo)
@Composable fun TransactionRow(title: String, subtitle: String?, amount: String, @DrawableRes icon: Int, color: Color,
    modifier: Modifier = Modifier, amountColor: Color = SobraColors.TextPrimary, badge: String? = null,
    onClick: (() -> Unit)? = null, caption: String? = null, contentDescription: String? = null,
    onClickLabel: String? = null, leading: (@Composable () -> Unit)? = null)
// leading substitui o círculo do ícone (ex.: miniatura do cartão). A linha vira 1 item p/ TalkBack.
@Composable fun DaySectionHeader(label: String, modifier: Modifier = Modifier, total: String? = null)
// o label é convertido para CAIXA ALTA (pt-BR); marcado como heading.
@Composable fun CategoryBreakdownRow(name: String, amount: String, fraction: Float, color: Color,
    @DrawableRes icon: Int?, modifier: Modifier = Modifier, limitText: String? = null, overLimit: Boolean = false)
// icon = null → bolinha da cor no lugar do ícone.
```
Delegam ao novo visual (assinaturas antigas intactas): `ExpenseRow` → `TransactionRow` (parcela vira
badge "2/6"), `ContributionRow` → `TransactionRow`, `CategoryRow` → `CategoryBreakdownRow`,
`BillRow` (estilo TransactionRow, sem borda própria). **Essas linhas não têm mais borda/card**:
coloque-as dentro de um `SectionCard` com `SectionDivider`/`SectionCardItems`.

### Cabeçalhos (C10, C19)
```kotlin
@Composable fun TopBar(title: String?, onBack: (() -> Unit)?, modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null, closeIcon: Boolean = false,
    backDescription: String? = null, iconTint: Color = SobraColors.TextPrimary)
@Composable fun SectionHeader(title: String, modifier: Modifier = Modifier,
    actionText: String? = null, onAction: (() -> Unit)? = null)    // sem margem lateral própria
```
`ChevronTitleHeader` e `BackHeader` delegam para `TopBar` (o `backText` do BackHeader vira
"Voltar para <backText>" no TalkBack). `TitleHeader` passou a usar `TitleL`. `CircleIconButton` é
agora um círculo perfeito (raio Full).

### Valores, arcos e teclado (C2–C5, C11–C13, C15–C17)
```kotlin
@Composable fun MonthSwitcher(month: YearMonth, onPrevious: () -> Unit, onNext: () -> Unit,
    modifier: Modifier = Modifier, canGoNext: Boolean = true, canGoPrevious: Boolean = true,
    onLabelClick: (() -> Unit)? = null)
@Composable fun ArcGauge(fraction: Float, modifier: Modifier = Modifier, trackColor: Color = SobraColors.Soft,
    progressColor: Color = SobraColors.Teal, strokeWidth: Dp = 12.dp, sweepDegrees: Float = 240f,
    content: @Composable BoxScope.() -> Unit = {})
// Em quadrado: círculo inteiro; em 200×120: círculo de 160 cujo arco termina na base; sem altura: quadrado.
// content fica no centro do círculo. Anima 700 ms (snap com "reduzir movimento").
@Composable fun ProgressRing(progress: Float, label: String, modifier: Modifier = Modifier)  // agora ArcGauge 96
@Composable fun AmountHero(label: String, amount: String, fraction: Float, caption: String,
    modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null)   // caption "" = sem legenda
@Composable fun DailyBudgetCard(perDay: String, daysLeft: Int, modifier: Modifier = Modifier,
    overBudget: Boolean = false, overBudgetText: String? = null, today: LocalDate = LocalDate.now())
fun daysLeftInMonth(today: LocalDate = LocalDate.now()): Int
@Composable fun FitAmountText(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier,
    minFontSize: TextUnit = 20.sp, textAlign: TextAlign = TextAlign.Center)   // diminui a fonte p/ caber
@Composable fun AmountDisplay(valueCents: Long, modifier: Modifier = Modifier, caption: String? = null,
    color: Color = SobraColors.TextPrimary)
@Composable fun AmountKeypad(onDigit: (Int) -> Unit, onBackspace: () -> Unit, modifier: Modifier = Modifier,
    onDoubleZero: (() -> Unit)? = null)
fun appendCentsDigit(cents: Long, digit: Int): Long; fun appendCentsDoubleZero(cents: Long): Long
fun removeCentsDigit(cents: Long): Long; fun centsToAmount(cents: Long): BigDecimal
fun amountToCents(amount: BigDecimal): Long; const val MAX_AMOUNT_CENTS = 99_999_999_999L
@Composable fun RoundActionButton(@DrawableRes icon: Int, label: String, onClick: () -> Unit,
    modifier: Modifier = Modifier, filled: Boolean = true)
@Composable fun <T> SegmentedTabs(options: List<T>, selected: T, label: @Composable (T) -> String,
    onSelect: (T) -> Unit, modifier: Modifier = Modifier)
@Composable fun QuickAmountChips(amounts: List<BigDecimal>, onPick: (BigDecimal) -> Unit,
    modifier: Modifier = Modifier, prefix: String = "")     // prefix "+" para "+R$ 50"
@Composable fun StatTile(label: String, value: String, @DrawableRes icon: Int, tint: Color,
    modifier: Modifier = Modifier, onClick: (() -> Unit)? = null)
```

### Outras mudanças visuais em componentes existentes (mesma assinatura)
- `PrimaryButton`/`SecondaryButton`/`DestructiveButton`/`CompactButton`: pílula (raio Full).
- `SoftField`/`WhiteField` (e derivados): caixa de 56, raio 16, label em `Caption`.
- `StepProgress`: um segmento de 4dp por passo (Teal/Border) + textos em `Caption`.
- `PickerDialog` (base de `MessageDialog`, `CategoryAmountDialog`, `AddContributionDialog`): bottom sheet
  raio 32 com alça; tocar fora fecha. `ExpenseDatePickerDialog` continua o calendário do Material.
- `GoalCard`: raio 24.
- Ícones novos: `ic_chevron_left_16`, `ic_backspace_24`.

### Não feito no pacote A (e por quê)
- `ConfirmationModal` não mostra a `TransactionRow` do gasto salvo: a assinatura `ConfirmationModal(onDismiss)`
  não recebe o gasto e a rota `dialog` não tem argumentos; mudar isso exigiria tocar em ViewModel/rotas.
- `SessionExpiredScreen` usa o humor `Normal`: não existe humor "sonolento" em `Mood` (Normal/Happy/Worried),
  e `PerdidinhoFigure` está fora dos pacotes.
- `CardChoiceList`, `CategoryChart`, `CreditCardArt`, `LoadingScreen`: só herdam os tokens; sem mudança de layout.
