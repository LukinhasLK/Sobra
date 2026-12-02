# Sobra

App Android de finanças pessoais: mostra quanto **sobra** da renda do mês depois dos gastos e ajuda a
guardar esse valor em objetivos. Em português do Brasil, só em reais.

| Pasta | O que é |
|---|---|
| `app/` | App Android (Kotlin + Jetpack Compose), 24 telas |
| `backend/` | API REST (Java 21 + Spring Boot + PostgreSQL + Flyway). Detalhes em [`backend/README.md`](backend/README.md) |
| `docs/` | Documentos de apoio. Publicação na loja: [`docs/google-play/`](docs/google-play/README.md) |

## Como rodar tudo junto

**1. Back end** (precisa do Docker, ou de um PostgreSQL 16 com os bancos `sobra` e `sobra_test`):

```bash
cd backend
docker compose up -d
./mvnw spring-boot:run        # sobe na porta 8084
```

**2. App**: abra a pasta raiz no Android Studio, aguarde o Gradle sincronizar e rode no **emulador**.
No emulador, `10.0.2.2` é o computador onde a API está rodando (`app/.../data/ApiConfig.kt`).
A versão debug libera HTTP só para esse endereço.

**3. Conta de teste**: crie uma pela tela de cadastro (a API valida a senha: 8 a 64 caracteres, sem senhas comuns).

## O que o app faz com a API

| Tela | Rotas |
|---|---|
| Cadastro, login, sair | `POST /auth/cadastro`, `/auth/login`, `/auth/logout` |
| Recuperar senha | `POST /auth/recuperar-senha` (hoje o e-mail só é registrado no log do servidor) |
| Renda e categorias | `PUT /configuracao/renda`, `/configuracao/categorias` |
| Home | `GET /home` |
| Gastos e nova despesa | `GET /despesas`, `POST /despesas` |
| Objetivos, detalhe, aporte | `GET/POST /objetivos`, `GET /objetivos/{id}`, `POST /objetivos/{id}/aportes` |
| Simular e salvas | `POST /simulacoes/calcular`, `POST/GET /simulacoes` |
| Perfil | `GET /perfil`, `PUT /perfil/notificacoes`, `DELETE /perfil` (excluir conta, com a senha) |

Sessão vencida ou token desconhecido leva à tela "Sessão expirada".

## Limites conhecidos

- Despesas podem ser editadas e apagadas; objetivos e aportes só podem ser criados e listados (decisão D-11).
- O envio real de e-mail da recuperação de senha ainda não existe no back end.
- As imagens dos objetivos são as 3 do app; a API guarda `imagem_url`, mas o catálogo ainda não foi decidido.

## Publicar no Google Play

Passo a passo em [`docs/google-play/README.md`](docs/google-play/README.md): hospedar o back end (Render, com
`render.yaml` e `backend/Dockerfile`), apontar o app para o servidor, criar a chave de upload, gerar o AAB e
preencher a Play Console. O back end serve a Política de Privacidade (`/privacidade.html`) e a página de
exclusão de conta (`/excluir-conta.html`), que a loja exige.

## Telas e apresentação

- `docs/telas/`: imagens das telas do app e do Perdidinho (geradas sem emulador; as de movimento são quadros parados das animações).
- `docs/apresentacao/Sobra-apresentacao.pdf`: apresentação do projeto para a turma, com a fala de cada integrante. O `sobra.html` ao lado é a fonte do PDF.
