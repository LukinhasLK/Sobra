# Publicar o Sobra no Google Play: passo a passo

Guia para quem nunca publicou um app. Siga na ordem: cada etapa depende da anterior.
Os arquivos de apoio desta pasta:

- [`seguranca-dos-dados.md`](seguranca-dos-dados.md): respostas sugeridas para o formulário "Segurança dos dados".
- [`ficha-da-loja.md`](ficha-da-loja.md): título, descrições, categoria, imagens.

> As regras e telas do Google Play mudam com frequência. Quando este guia disser "hoje", confira no link oficial
> indicado antes de decidir. Os valores em dólar são aproximados.

---

## 1. Hospedar o back end

O app no celular de outras pessoas não alcança o seu computador. A API precisa ficar num servidor na internet,
com **HTTPS** (o app de produção não aceita HTTP).

### Caminho principal: Render

O repositório já tem tudo pronto:

- `backend/Dockerfile`: monta a imagem da API (Java 21, usuário sem privilégios, perfil `prod`).
- `render.yaml` (na raiz): o "Blueprint" do Render, que cria a API e o banco PostgreSQL de uma vez.

Passos:

1. Suba o repositório para o GitHub (pode ser privado).
2. Crie uma conta em <https://render.com> e conecte o GitHub.
3. No painel: **New + → Blueprint** → escolha o repositório → **Apply**.
   O Render lê o `render.yaml` e cria:
   - `sobra-db`: o PostgreSQL 16;
   - `sobra-api`: a API, construída a partir de `backend/Dockerfile`.
4. Aguarde o primeiro deploy (alguns minutos: ele baixa as dependências e compila).
   Na subida, o Flyway cria as tabelas sozinho (`V001` e `V002`). Os dados de exemplo (`V003`) **não** entram em produção.
5. Copie a URL do serviço, no topo da página do `sobra-api`. Algo como `https://sobra-api.onrender.com`.
   Ela já é HTTPS.

**Banco de dados: não precisa configurar nada.** O Render entrega a variável `DATABASE_URL` no formato
`postgresql://usuario:senha@host/banco`, e a API converte para o formato JDBC ao subir (`config/UrlBanco.java`).
Se preferir configurar à mão (outro provedor, por exemplo), defina `SOBRA_DB_URL` (`jdbc:postgresql://host:5432/banco`),
`SOBRA_DB_USUARIO` e `SOBRA_DB_SENHA`: elas têm prioridade sobre `DATABASE_URL`.

**Link de nova senha:** a API usa `RENDER_EXTERNAL_URL` (que o Render preenche) para montar o link
`/redefinir-senha.html`. Se usar um domínio próprio, defina `SOBRA_URL_PUBLICA=https://seu-dominio`.

**Confira se está no ar** (troque pela sua URL):

| Abra no navegador | Esperado |
|---|---|
| `https://sobra-api.onrender.com/api/v1/saude` | `{"status":"ok"}` |
| `https://sobra-api.onrender.com/privacidade.html` | A Política de Privacidade |
| `https://sobra-api.onrender.com/excluir-conta.html` | A página de exclusão de conta |

### Cuidados com os planos grátis

- **API grátis "dorme"** depois de uns 15 minutos sem uso. O primeiro acesso depois disso demora perto de 1 minuto,
  e o app desiste em 15 segundos (mostra "Não foi possível conectar"). Para testar, serve; para usuários de verdade,
  mude o `plan` da API para `starter` (pago, sempre ligado).
- **Banco grátis expira** (hoje, 30 dias depois de criado) e não tem backup. Para produção, use um plano pago
  (`basic-256mb` ou maior no `render.yaml`, ou mude no painel). Confira preços e regras em <https://render.com/pricing>.
- O Render não tem servidor no Brasil; escolha a região mais próxima (ex.: Virginia, nos EUA). A Política de
  Privacidade já menciona que os dados podem ficar fora do Brasil.
- O limite de tentativas de login fica na memória da API: use **uma instância só** (o padrão).

### Alternativas

- **Railway** (<https://railway.app>): crie um projeto, adicione um PostgreSQL e um serviço a partir do repositório
  com *Root Directory* = `backend` (ele acha o `Dockerfile`). Em *Variables* do serviço, defina
  `DATABASE_URL=${{Postgres.DATABASE_URL}}`. Gere um domínio em *Settings → Networking*.
- **Fly.io** (<https://fly.io>): `cd backend && fly launch` (usa o `Dockerfile`), depois `fly postgres create`
  e `fly postgres attach` (cria a `DATABASE_URL`). Precisa de cartão de crédito.

Em qualquer uma: `SPRING_PROFILES_ACTIVE=prod` já vem no Dockerfile, a porta vem de `PORT`, e o HTTPS é feito
pela própria hospedagem (o perfil `prod` recusa HTTP puro, exceto em `/api/v1/saude`, usado na checagem de saúde).

---

## 2. Apontar o app para o servidor

O app lê o endereço da API da propriedade do Gradle **`SOBRA_API_URL`**, usada na versão *release*.
A versão *debug* continua usando `http://10.0.2.2:8084/api/v1` (o seu computador, visto do emulador).

Defina a URL **com `/api/v1` no fim**, de um destes jeitos:

- Em `~/.gradle/gradle.properties` (vale para todos os projetos do seu computador e não vai para o Git; recomendado):
  ```properties
  SOBRA_API_URL=https://sobra-api.onrender.com/api/v1
  ```
  No Windows, o arquivo fica em `C:\Users\SEU_USUARIO\.gradle\gradle.properties`.
- Em `gradle.properties` na raiz do projeto (vai para o Git; tudo bem, a URL não é segredo).
- Na linha de comando, só para aquele build:
  ```bash
  ./gradlew :app:bundleRelease -PSOBRA_API_URL=https://sobra-api.onrender.com/api/v1
  ```

Teste antes de publicar: gere um APK release (ou instale pelo teste interno, etapa 7), crie uma conta e confira se
os dados aparecem.

---

## 3. Criar a chave de upload (keystore)

Todo app no Google Play é assinado. Você assina com a **chave de upload**; o Google confere e reassina com a chave
do app (isso se chama **Assinatura de apps do Google Play** / *Play App Signing*, e vem ligado por padrão para apps
novos: **deixe ligado**).

> **Guarde a chave e as senhas com muito cuidado, fora do repositório** (ex.: pasta pessoal + cópia num pen drive
> ou gerenciador de senhas). Sem ela você não consegue enviar atualizações. Com o Play App Signing ligado, dá para
> pedir ao Google a troca da chave de upload perdida (Play Console → Configuração → Integridade do app), mas leva
> alguns dias. Sem o Play App Signing, perder a chave = nunca mais atualizar o app.

### Opção A: pelo Android Studio

1. **Build → Generate Signed App Bundle or APK** → **Android App Bundle** → **Next**.
2. Em *Key store path*, clique em **Create new...**.
3. Preencha:
   - *Key store path*: um arquivo **fora do projeto**, ex.: `C:/Users/voce/chaves/sobra-upload.jks`;
   - *Password* e *Confirm*: uma senha forte (anote);
   - *Alias*: `upload`; *Password* da chave: pode ser a mesma;
   - *Validity (years)*: 25 ou mais;
   - *First and Last Name*: seu nome (o resto é opcional).
4. **OK**. Pode cancelar o assistente depois disso: o build oficial usa o `keystore.properties` abaixo.

### Opção B: pelo terminal (`keytool`, vem com o Java)

```bash
keytool -genkeypair -v -keystore ~/chaves/sobra-upload.jks -alias upload \
        -keyalg RSA -keysize 2048 -validity 10000
```

Ele pergunta as senhas e seu nome. (Se o comando não existir, use o do Java do Android Studio:
`"C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe"` no Windows.)

### Ligar a chave ao build

Crie o arquivo **`keystore.properties` na raiz do repositório** (ao lado do `settings.gradle.kts`).
Ele está no `.gitignore`: **nunca** faça commit dele.

```properties
# Caminho completo do .jks (use / mesmo no Windows)
storeFile=C:/Users/voce/chaves/sobra-upload.jks
storePassword=SENHA_DO_KEYSTORE
keyAlias=upload
keyPassword=SENHA_DA_CHAVE
```

Confira com `git status` que ele **não** aparece para commit.

---

## 4. Gerar o AAB (o arquivo que vai para a loja)

```bash
./gradlew :app:bundleRelease          # no Windows: gradlew.bat :app:bundleRelease
```

O arquivo sai em `app/build/outputs/bundle/release/app-release.aab`.

**A cada envio para a Play Console, aumente o `versionCode`** em `app/build.gradle.kts` (1, 2, 3...;
a loja recusa um número repetido). O `versionName` ("1.0", "1.0.1"...) é o que as pessoas veem; mude quando quiser.

---

## 5. Conta de desenvolvedor

1. Acesse <https://play.google.com/console/signup> com a conta Google que vai ser dona do app.
2. Escolha o tipo:
   - **Pessoal**: para pessoa física (o seu caso, provavelmente);
   - **Organização**: para empresa; exige número D-U-N-S, que é gratuito mas demora.
3. Pague a taxa única de **US$ 25** (cartão internacional).
4. Faça a **verificação de identidade** (documento com foto; pode pedir comprovante de endereço) e confirme o
   telefone. Pode levar alguns dias. O nome verificado aparece na loja como desenvolvedor.

### Regra do teste fechado para contas pessoais novas

Hoje, contas **pessoais** criadas a partir de novembro de 2023 só podem publicar em produção depois de rodar um
**teste fechado com pelo menos 12 testadores que aceitaram o convite e ficaram inscritos por 14 dias seguidos**.
Confirme a regra atual na página oficial:
<https://support.google.com/googleplay/android-developer/answer/14151465>.

Comece a juntar os 12 testadores cedo (colegas de turma, família): cada um precisa de uma conta Google e de um
celular Android, e precisa **continuar inscrito** durante os 14 dias. Ponha uns 15 para ter folga.

---

## 6. Criar o app no Play Console

**Todos os apps → Criar app**:

- Nome: `Sobra: controle de gastos` (ou outro de até 30 caracteres; veja `ficha-da-loja.md`);
- Idioma padrão: Português (Brasil);
- App ou jogo: **App**; Gratuito ou pago: **Gratuito** (não dá para mudar para pago depois);
- Aceite as declarações.

Depois, no **Painel**, a seção "Configurar o app" lista as tarefas. As respostas para o Sobra:

### Ficha da loja principal
Use os textos e as imagens de [`ficha-da-loja.md`](ficha-da-loja.md). Categoria: **Finanças**.
E-mail de contato: o mesmo `[E-MAIL DE CONTATO]` da Política de Privacidade.

### Política de Privacidade
URL: `https://SUA-URL/privacidade.html`.
**Antes**, edite `backend/src/main/resources/static/privacidade.html` e troque os campos marcados em amarelo:
`[NOME DO RESPONSÁVEL]`, `[E-MAIL DE CONTATO]`, `[NOME DO PROVEDOR, ex.: Render]` e `[PRAZO DOS BACKUPS, ex.: 7 dias]`.
Faça o deploy de novo e confira a página no navegador.

### Acesso ao app
Escolha **"Todas ou algumas funcionalidades estão restritas"** (precisa de login) e informe uma conta de teste:

1. No app de produção (ou pelo `POST /auth/cadastro` no servidor de produção), crie uma conta só para a revisão,
   ex.: `revisao.sobra@SEU-DOMINIO` com uma senha forte;
2. Configure renda e categorias e lance alguns gastos e um objetivo, para o revisor ver o app com dados;
3. Informe e-mail e senha no formulário, com a instrução: "Entre com o e-mail e a senha abaixo".

Não exclua essa conta enquanto o app estiver em revisão ou publicado.

### Anúncios
**Não, o app não contém anúncios.**

### Classificação do conteúdo
Preencha o questionário (categoria: **Todos os outros tipos de app** / utilitário). Para o Sobra, as respostas são
"não" para violência, sexo, linguagem imprópria, drogas, jogos de azar, compras e conteúdo gerado por usuários
compartilhado (cada pessoa só vê os próprios dados). O resultado esperado é Livre / Classificação 3+.

### Público-alvo e conteúdo
Faixa etária: **18 anos ou mais** (é um app de finanças e a Política de Privacidade diz isso).
O app não é voltado para crianças.

### Segurança dos dados
Siga [`seguranca-dos-dados.md`](seguranca-dos-dados.md). Lá também está a URL de exclusão de conta.

### Exclusão de conta
O Google pede um link onde a pessoa possa pedir a exclusão **sem reinstalar o app**:
`https://SUA-URL/excluir-conta.html`. No app, o caminho é **Perfil → Excluir conta**.
A exclusão é imediata e apaga todos os dados no servidor (`DELETE /api/v1/perfil`).

### Recursos financeiros (declaração)
Em **Conteúdo do app → Recursos financeiros**, declare que o app é de **gestão de finanças pessoais**
(orçamento e controle de gastos). Os nomes das opções mudam com o tempo; o importante:
o Sobra **não** oferece empréstimo, banco, cartão, pagamentos, investimento, cripto nem consultoria.
A simulação de juros é só uma estimativa (o app não aplica dinheiro em lugar nenhum).

### Outros itens do painel
- **App governamental**: não. **Saúde**: não. **App de notícias**: não.
- **Permissão de notificações** (`POST_NOTIFICATIONS`): não precisa de declaração. O app pede a permissão no Android 13+
  para o lembrete diário do Perdidinho, e a notificação é criada no próprio aparelho (WorkManager).
- **ID de publicidade**: o app não usa. Responda "Não".

---

## 7. Teste interno → teste fechado → produção

1. **Teste interno** (rápido, até 100 pessoas, sem revisão demorada):
   *Testar e lançar → Teste → Teste interno → Criar nova versão* → envie o `app-release.aab` → adicione seu e-mail
   na lista de testadores → abra o link de convite no celular e instale pela Play Store.
   Teste tudo com o servidor de produção: cadastro, login, gastos, objetivos, simulação, notificação, excluir conta.
2. **Teste fechado** (o que conta para a regra dos 12 testadores):
   *Teste fechado → Criar faixa* (ou use "Alpha") → envie o mesmo AAB (ou um novo, com `versionCode` maior) →
   crie uma lista de e-mails com os testadores → envie para revisão. Depois de aprovado, mande o link de inscrição
   para eles. Conte 14 dias **a partir de quando os 12 estiverem inscritos**. Corrija o que aparecer e envie
   versões novas na mesma faixa (cada uma com `versionCode` maior).
3. **Produção**: no Painel, clique em **Solicitar acesso à produção** e responda as perguntas sobre o teste
   (quantas pessoas testaram, o que mudou). Depois da liberação: *Produção → Criar nova versão* → AAB → revisão.
   A primeira revisão pode levar de alguns dias a algumas semanas.

---

## Checklist final

Servidor
- [ ] API no ar com HTTPS; `/api/v1/saude` responde `{"status":"ok"}`
- [ ] Plano pago (ou ciente de que o grátis dorme e o banco expira) e backup do banco ligado
- [ ] `privacidade.html` com nome, e-mail, provedor e prazo de backup preenchidos, e publicada
- [ ] `excluir-conta.html` abre e funciona (teste com uma conta descartável)
- [ ] Sabendo que o envio real de e-mail (recuperação de senha) ainda não existe: veja `backend/README.md`

App
- [ ] `SOBRA_API_URL` apontando para a URL de produção (com `/api/v1`)
- [ ] Chave de upload criada, guardada fora do repositório e com cópia de segurança
- [ ] `keystore.properties` na raiz, **fora do Git**
- [ ] `versionCode` maior que o do último envio
- [ ] `./gradlew :app:bundleRelease` gera o `app-release.aab`
- [ ] Testado no celular pelo teste interno, contra o servidor de produção
- [ ] Perfil → Excluir conta funciona

Play Console
- [ ] Conta de desenvolvedor paga e identidade verificada
- [ ] Ficha da loja: título, descrições, ícone 512×512, gráfico 1024×500, 2 a 8 capturas de tela
- [ ] Política de Privacidade (URL), Acesso ao app (conta de teste), Anúncios (não)
- [ ] Classificação do conteúdo, Público-alvo (18+), Recursos financeiros
- [ ] Segurança dos dados e URL de exclusão de conta
- [ ] Teste fechado com 12+ testadores por 14 dias seguidos (conta pessoal)
- [ ] Acesso à produção solicitado e aprovado
