# Ficha da loja

Textos e imagens para **Presença na loja → Ficha da loja principal** (idioma: Português do Brasil).
Ajuste à vontade; os limites de caracteres estão indicados e os textos abaixo já cabem neles.

## Nome do app (até 30 caracteres)

```
Sobra: controle de gastos
```

(25 caracteres.) Alternativas: `Sobra - Finanças pessoais` (25), `Sobra: quanto sobra no mês` (26).
Evite palavras como "grátis", "nº 1" ou emojis no nome: a política da Play não permite.

## Descrição curta (até 80 caracteres)

```
Veja quanto sobra no mês, anote seus gastos e guarde dinheiro para seus sonhos.
```

(79 caracteres.)

## Descrição completa (até 4.000 caracteres)

```
O Sobra mostra, de um jeito simples, quanto sobra da sua renda depois dos gastos do mês, e ajuda você a guardar esse valor para o que importa.

COMECE EM 2 MINUTOS
• Informe sua renda mensal.
• Escolha as categorias que fazem parte da sua vida (Moradia, Alimentação, Transporte, Saúde, Educação, Lazer e Outros) e, se quiser, uma estimativa de gasto para cada uma.

SEUS GASTOS SOB CONTROLE
• Anote cada gasto com descrição, categoria, valor e data.
• Errou? Edite ou apague o gasto quando quiser.
• Veja na tela inicial a renda, o total gasto e quanto ainda está disponível no mês.
• Gráfico por categoria mostra para onde o dinheiro está indo.

OBJETIVOS QUE SAEM DO PAPEL
• Crie objetivos com valor e prazo: viagem, reserva de emergência, curso, celular novo.
• O Sobra calcula quanto guardar por mês.
• Registre aportes mensais ou extras e acompanhe o progresso.
• Veja a previsão de quando você vai chegar lá.

SIMULE O FUTURO
• Simule quanto um valor inicial mais aportes mensais podem render com juros compostos.
• Veja a evolução mês a mês e salve as simulações para comparar depois.

CONHEÇA O PERDIDINHO
O Perdidinho é o mascote do Sobra. Ele acompanha seu mês e dá uma força:
• Dicas de acordo com os seus números, sem julgamento.
• Perguntas rápidas, como "Posso gastar R$ 50 hoje?", respondidas com base no que sobra.
• Desafios da semana para criar o hábito de guardar.
• Troquinho: depois de anotar um gasto, ele sugere guardar a diferença até o próximo múltiplo de R$ 5 num objetivo.
• Nível de poupador e conquistas para comemorar cada passo.
• Resumo do mês para você entender como foi.
• Lembrete diário opcional, para não esquecer de anotar os gastos.
Prefere sem mascote? É só desligar no Perfil.

PRIVACIDADE EM PRIMEIRO LUGAR
• Sem anúncios.
• Sem rastreamento nem ferramentas de análise de terceiros.
• Não vendemos seus dados.
• Senha guardada só em forma criptografada (Argon2id) e comunicação sempre por HTTPS.
• Você pode excluir sua conta e todos os seus dados a qualquer momento, direto no app.

O Sobra não se conecta ao seu banco: você anota os valores e tem controle total do que informa. A simulação é uma estimativa e não é recomendação de investimento.

Feito no Brasil, em português e em reais.
```

## Categoria e tags

- **Tipo**: App · **Categoria**: **Finanças**
- **Tags** (a Play deixa escolher até 5 de uma lista): Orçamento, Controle de gastos, Finanças pessoais,
  Economia/poupança, Planejamento financeiro (escolha as mais próximas que aparecerem).
- **E-mail de contato**: `[E-MAIL DE CONTATO]` (o mesmo da Política de Privacidade). Site e telefone são opcionais.

## Imagens

### Ícone do app
- **512 × 512 px**, PNG de 32 bits (com transparência), até 1 MB.
- **Pronto:** `docs/google-play/icone-512.png` (o Perdidinho nas cores do app, o mesmo desenho do ícone
  adaptativo em `app/src/main/res/drawable/ic_launcher_*.xml`). A Play aplica o arredondamento e a sombra
  sozinha: por isso o arquivo é quadrado, sem cantos nem sombra.

### Gráfico de recursos (feature graphic)
- **1024 × 500 px**, JPEG ou PNG de 24 bits (**sem transparência**), até 15 MB.
- Sugestão: fundo verde do app (`#0d9488`), o nome "Sobra", a frase "Veja quanto sobra no mês" e o Perdidinho.
  Deixe as bordas sem texto importante (podem ser cortadas em alguns lugares).

### Capturas de tela do celular (2 a 8)

Regras da Play: PNG ou JPEG, cada lado entre 320 e 3.840 px, e **o lado maior não pode passar de 2 vezes o menor**.
Para aparecer nas recomendações, o recomendado é pelo menos 1080 px no lado menor e proporção 9:16.

**Atenção:** as imagens em `docs/telas/` têm **804 × 1748 px** (proporção 2,17), então **não passam** na regra
do "2 vezes" do jeito que estão (e `10b-home-inteira.png`, 804 × 2600, menos ainda). Duas saídas:

1. **Melhor:** tirar capturas novas do emulador com um aparelho 1080 × 1920 (ex.: Pixel 2/Pixel 3 no AVD Manager),
   com uma conta de demonstração cheia de dados bonitos.
2. **Rápida (já feita):** as 8 da tabela abaixo já estão ajustadas para **1080 × 1920** em
   `docs/google-play/capturas/` (numeradas na ordem sugerida, com margem na cor de fundo do app).
   Para ajustar outra tela do mesmo jeito, com o ImageMagick:
   ```bash
   magick docs/telas/10-home.png -resize x1920 -background "#FAF8F5" -gravity center -extent 1080x1920 home-play.png
   ```

Ordem sugerida (conta a história do app):

| # | Arquivo em `docs/telas/` | Mensagem para escrever em cima (opcional) |
|---|---|---|
| 1 | `perdidinho-home.png` | Veja quanto sobra no mês |
| 2 | `12-gastos.png` | Todos os gastos num só lugar |
| 3 | `13-novo-gasto.png` | Anote um gasto em segundos |
| 4 | `17-detalhe-objetivo.png` | Acompanhe seus objetivos |
| 5 | `19-resultado-simulacao.png` | Simule quanto seu dinheiro rende |
| 6 | `perdidinho-perguntar.png` | Pergunte ao Perdidinho |
| 7 | `perdidinho-desafios.png` | Desafios para criar o hábito |
| 8 | `perdidinho-conquistas.png` | Conquistas e nível de poupador |

Não use telas de erro, carregamento ou sessão expirada, nem imagens com dados pessoais reais.

### Opcionais
- Vídeo promocional (link do YouTube): pode ficar para depois.
- Capturas para tablet: só são exigidas se o app for anunciado para tablets; pode deixar sem.
