# Segurança dos dados: respostas sugeridas

Formulário da Play Console em **Conteúdo do app → Segurança dos dados**. As respostas abaixo foram tiradas do
código do Sobra (dezembro de 2026). **Você, como responsável pelo app, é quem responde pelas respostas finais**:
se o app ou o servidor mudarem (ex.: adicionar Firebase, Crashlytics, anúncios ou envio de e-mail por um serviço
externo), revise o formulário e a Política de Privacidade.

Ajuda oficial do formulário: <https://support.google.com/googleplay/android-developer/answer/10787469>.

---

## Parte 1: Coleta e segurança

| Pergunta | Resposta | Por quê |
|---|---|---|
| O app coleta ou compartilha algum dos tipos de dados do usuário exigidos? | **Sim** | Nome, e-mail e dados financeiros vão para o servidor. |
| Todos os dados coletados são criptografados em trânsito? | **Sim** | Em produção a API só aceita HTTPS (perfil `prod`, `sobra.exigir-https`). |
| Você oferece uma forma de os usuários solicitarem a exclusão dos dados? | **Sim** | No app (Perfil → Excluir conta) e pela web. |

**URL de exclusão de conta** (pedida no formulário e na seção "Exclusão de conta"):
`https://SUA-URL/excluir-conta.html`

Se perguntarem se é possível apagar **só alguns dados** sem excluir a conta: sim, despesas podem ser apagadas
uma a uma no app. Objetivos, aportes e simulações, hoje, só somem com a exclusão da conta.

## Parte 2: Tipos de dados

Marque **apenas** estes. Para todos: **Coletado = sim**, **Compartilhado = não**, **Processado de forma efêmera = não**.

(A hospedagem guarda os dados a seu pedido, como prestadora de serviço; pela regra da Play isso **não** conta
como "compartilhar".)

### Informações pessoais

| Tipo | Obrigatório ou opcional | Finalidades |
|---|---|---|
| **Nome** | Obrigatório (o cadastro pede) | Funcionalidade do app, Gerenciamento da conta |
| **Endereço de e-mail** | Obrigatório (é o login) | Funcionalidade do app, Gerenciamento da conta |

Não marque: endereço, telefone, raça, religião, orientação sexual, outras informações.

### Informações financeiras

| Tipo | Obrigatório ou opcional | Finalidades |
|---|---|---|
| **Outras informações financeiras** | Obrigatório (sem renda e gastos o app não funciona) | Funcionalidade do app |

O que entra aqui: renda mensal, estimativas por categoria, despesas (descrição, categoria, valor, data), objetivos
e aportes, simulações salvas.

Não marque: **Informações de pagamento do usuário** (o app não pede cartão nem conta bancária),
**Histórico de compras** (o app não vende nada), **Pontuação de crédito**.

### O que NÃO marcar (e por quê)

| Tipo da Play | Por que não |
|---|---|
| Localização | O app não pede localização. O IP só é usado na memória do servidor, por minutos, para limitar tentativas de login; não é gravado nem usado para localizar ninguém. |
| Identificadores do dispositivo ou outros | O app não usa ID de publicidade nem ID do aparelho. O token de sessão é aleatório, criado pelo servidor no login, e serve só para manter a pessoa conectada. |
| Atividade no app / Interações | Não há analytics. O servidor registra só metadados técnicos por requisição (rota, status, duração, id interno da conta), sem conteúdo, para operação e segurança. |
| Informações e desempenho do app (falhas, diagnóstico) | Não há Crashlytics nem relatório de falhas enviado. |
| Mensagens, fotos, vídeos, áudio, arquivos, agenda, contatos, saúde | O app não acessa nada disso. |

### Dados que ficam só no aparelho

Não entram no formulário (a Play considera "coletado" só o que sai do aparelho): o token de sessão e as
preferências do Perdidinho (SharedPreferences, com backup do Android desligado). A notificação diária é
gerada no próprio aparelho, sem serviço de push.

## Parte 3: Conferência

Depois de enviar, a Play mostra um resumo como o da loja. Ele deve dizer, em resumo:

- **Nenhum dado compartilhado com terceiros**
- **Dados coletados**: Informações pessoais (nome, e-mail), Informações financeiras (outras)
- **Os dados são criptografados em trânsito**
- **Você pode solicitar a exclusão dos dados**

Compare com a [Política de Privacidade](../../backend/src/main/resources/static/privacidade.html): as duas precisam
dizer a mesma coisa. Se uma mudar, mude a outra.
