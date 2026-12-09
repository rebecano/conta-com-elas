# Conta com Elas

Conta digital que analisa cada transferência com um modelo de machine learning, retém ou bloqueia as suspeitas e tem uma assistente virtual, a Lia, que explica a decisão à cliente. Projeto final do bootcamp #elastech (PagBank e SoulCode), desenvolvido pela Equipe 8.

[![CI](https://github.com/rebecano/conta-com-elas/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/rebecano/conta-com-elas/actions/workflows/ci.yml)

**Acesse:** https://conta-com-elas-site.onrender.com

> O deploy usa o plano gratuito do Render: se o site ficar um tempo sem uso, o primeiro acesso pode levar cerca de um minuto para carregar.

## A ideia

Golpes financeiros costumam esvaziar a reserva da vítima de uma vez, sob pressão e com pressa. A Conta com Elas foi construída a partir do que os dados do nosso Projeto 3 (detector de fraudes) mostraram:

| O que os dados mostraram | Decisão no produto |
|---|---|
| As 35 transferências que levaram mais de 80% do saldo da poupança eram fraudes | **Cofre Delas:** resgatar mais da metade do Cofre exige 24 horas de espera, que a cliente pode cancelar |
| O horário da transação não tem relação com a fraude | Não criamos limite para transferências noturnas |
| Entre 0,3 e 0,5 de probabilidade, pedir confirmação é melhor do que bloquear | Três níveis de decisão: liberar, reter para confirmação e bloquear |

## Funcionalidades

- **Conta digital:** cadastro, login, depósito, saque, transferência por Pix ou TED, extrato e QR code para receber
- **Prevenção de fraude:** toda transferência passa pelo modelo (Random Forest) antes de o saldo mudar
- **Cofre Delas:** reserva separada da conta, com prazo de segurança para resgates grandes
- **Confirmação por reconhecimento facial:** a cliente confirma com o rosto uma transferência retida
- **Assistente Lia:** tira dúvidas sobre saldo, extrato e transferências retidas, com memória da conversa
- **Painel da analista:** fila de transações retidas para liberar ou recusar
- **Acessibilidade:** VLibras, opção de texto maior, navegação por teclado e suporte a leitores de tela

## Como o sistema decide uma transferência

1. Validações de domínio (RN04 a RN08): valor positivo, saldo suficiente, conta ativa, destino diferente da origem e limite diário de R$ 5.000,00.
2. O backend envia os dados da transação ao serviço de previsão, que devolve a probabilidade de fraude.
3. Decisão:

| Probabilidade | Resultado |
|---|---|
| Abaixo de 0,3 | **Concluída** |
| De 0,3 a 0,5 | **Retida** (RN10): o valor fica reservado até a confirmação facial ou a decisão da analista |
| A partir de 0,5 | **Bloqueada** (RN09): o dinheiro não sai da conta |
| Serviço fora do ar | **Retida** (RN11): falha segura, a transferência nunca é liberada sem análise |

## Tecnologias

| Parte | Tecnologias |
|---|---|
| `backend/` | Java 17, Spring Boot 4, Spring Data JPA, H2, Spring Security com JWT, Bean Validation, springdoc (Swagger), JUnit e MockMvc |
| Assistente | Spring AI 2 com Groq (modelo `openai/gpt-oss-120b`), memória por cliente e ferramentas (`@Tool`) |
| `ml/` | Python, scikit-learn 1.6.1, pandas, FastAPI e Uvicorn |
| `view/` | HTML, CSS e JavaScript sem framework, face-api.js, qrcodejs e VLibras |
| Deploy e CI | Render (Docker) e GitHub Actions |

## Estrutura do repositório

```
conta-com-elas/
├── backend/   → API Java em camadas (controller, service, repository, model, dto, exception, security, ai, client)
├── ml/        → notebook do Projeto 3, modelo treinado e serviço FastAPI de previsão
├── view/      → front (uma página por tela)
├── docs/      → identidade visual e roteiro da demonstração
└── .env.example
```

As pastas `ml/` e `view/` têm READMEs próprios com mais detalhes: [ml](ml/README.md) e [view](view/README.md).

## Como rodar localmente

São três partes, cada uma num terminal. Os comandos abaixo são para o PowerShell, no Windows.

### 1. Serviço de previsão (Python 3.11 ou mais recente)

```powershell
cd ml
python -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
uvicorn api.main:app --reload
```

Confira em http://localhost:8000/saude: a resposta deve informar 27 colunas.

### 2. API Java (JDK 17 ou mais recente)

Defina as variáveis de ambiente (veja a tabela abaixo e o arquivo `.env.example`) e rode:

```powershell
cd backend
$env:JWT_SECRET="seu_segredo_em_base64"
$env:GROQ_API_KEY="sua_chave_do_groq"
$env:APP_AI_ENABLED="true"
$env:SPRING_AI_MODEL_CHAT="openai"
.\mvnw.cmd spring-boot:run
```

- Swagger: http://localhost:8080/swagger-ui/index.html (use o botão **Authorize** com o token do login)
- Testes: `.\mvnw.cmd test`

Para gerar o `JWT_SECRET` no PowerShell:

```powershell
$b = New-Object byte[] 32; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b)
```

### 3. Front

No topo de `view/js/api.js`, troque o `API_URL` para `http://localhost:8080` (no repositório ele aponta para a API publicada). Depois:

```powershell
cd view
python -m http.server 5500
```

Abra http://localhost:5500.

## Variáveis de ambiente

| Variável | Obrigatória | Padrão | Para que serve |
|---|---|---|---|
| `JWT_SECRET` | Sim | — | Segredo do token de login (Base64 de 32 bytes) |
| `GROQ_API_KEY` | Para a Lia | — | Chave da API do Groq |
| `APP_AI_ENABLED` | Para a Lia | `false` | Liga a rota do chat (`true`) |
| `SPRING_AI_MODEL_CHAT` | Para a Lia | `none` | Liga a conexão com o Groq (`openai`) |
| `ML_API_URL` | Não | `http://localhost:8000` | Endereço do serviço de previsão |
| `CORS_ORIGENS` | Não | `http://localhost:5500,http://127.0.0.1:5500` | Endereços do front que podem chamar a API |
| `COFRE_ESPERA_MINUTOS` | Não | `1440` (24 h) | Espera do resgate grande do Cofre (use `2` na demonstração) |
| `BIOMETRIA_CARENCIA_MINUTOS` | Não | `1440` (24 h) | Tempo até o rosto cadastrado passar a valer (use `1` na demonstração) |
| `CARREGAR_DADOS_DEMO` | Não | `always` | Carrega os dados de demonstração ao iniciar (`never` desliga) |
| `H2_CONSOLE` | Não | `false` | Console do banco H2; mantenha desligado no deploy |

Nenhuma chave ou segredo fica no código: tudo vem de variáveis de ambiente.

## Dados de demonstração

O sistema inicia com pessoas fictícias, todas com a senha `demo123`:

| E-mail | Perfil | Cenário |
|---|---|---|
| `ana@demo.com` | Cliente | R$ 3.000,00 na conta e R$ 2.000,00 no Cofre |
| `bia@demo.com` | Cliente | Tem uma transferência retida na fila da analista |
| `rafa@demo.com` | Cliente | Conta recente, destino novo para a Ana |
| `cida@demo.com` | Cliente | 68 anos e muitas operações em 24 horas |
| `marcos@demo.com` | Cliente | Destino da transferência bloqueada |
| `analista@demo.com` | Analista | Revisa as transações retidas |

Cenários prontos: Ana → Bia, R$ 100,00 (concluída); Ana → Rafa, R$ 2.700,00 (retida); Cida → Marcos, R$ 2.700,00 (bloqueada). O passo a passo completo está em [docs/roteiro-demonstracao.md](docs/roteiro-demonstracao.md).

Como o banco é em memória, os dados voltam ao estado inicial sempre que a API reinicia.

## Principais rotas da API

| Método e rota | Perfil | O que faz |
|---|---|---|
| `POST /api/auth/cadastro` | Público | Cria a cliente e as contas |
| `POST /api/auth/login` | Público | Devolve o token JWT |
| `GET /api/clientes/eu` | Cliente | Dados da cliente logada |
| `GET /api/contas/{id}/saldo` e `/extrato` | Cliente | Saldo e últimas movimentações |
| `POST /api/transacoes/deposito`, `/saque` e `/transferencia` | Cliente | Movimentações (a transferência passa pelo modelo) |
| `POST /api/cofre/guardar` e `/resgatar` | Cliente | Cofre Delas |
| `POST /api/cofre/resgatar/{id}/cancelar` | Cliente | Cancela um resgate agendado |
| `POST`, `GET` e `DELETE /api/biometria` | Cliente | Cadastra, consulta e exclui o reconhecimento facial |
| `POST /api/biometria/transacoes/{id}/confirmar` | Cliente | Confirma com o rosto uma transferência retida |
| `POST /api/chat` | Cliente | Conversa com a Lia |
| `GET /api/analista/transacoes-retidas` | Analista | Fila de transações retidas |
| `PUT /api/analista/transacoes/{id}/liberar` e `/recusar` | Analista | Decide uma transação retida |

A lista completa, com exemplos, está no Swagger.

## Segurança e privacidade

- Senhas com BCrypt, login com JWT e perfis CLIENTE e ANALISTA; uma cliente nunca acessa a conta de outra.
- Bloqueio temporário após 5 tentativas de login erradas.
- Biometria tratada como dado sensível (LGPD): consentimento explícito, só o vetor numérico do rosto é guardado (nunca a foto), exclusão a qualquer momento e 24 horas de carência após o cadastro, para que um invasor não consiga cadastrar o próprio rosto e confirmar transferências.
- A probabilidade de fraude aparece só para a analista.
- A Lia nunca pede senha, código ou dados de cartão, e só acessa os dados da cliente logada.

## Limitações conhecidas

- Banco H2 em memória: os dados não persistem entre reinícios.
- O modelo foi treinado com uma base simulada pequena e não percebe engenharia social.
- O reconhecimento facial não tem prova de vida, e o vetor do rosto é guardado sem criptografia.
- O token fica no `localStorage` do navegador e não há logout no servidor.
- O serviço de previsão não tem autenticação própria e deve ficar acessível só ao backend.

## Equipe 8

| Integrante | GitHub |
|---|---|
| Eduarda Valmor | [@dudavalmor](https://github.com/dudavalmor) |
| Ester Miranda | [@estrmrnd](https://github.com/estrmrnd) |
| Mariana Rodrigues | [@MariRodrig](https://github.com/MariRodrig) |
| Rebeca Oliveira | [@rebecano](https://github.com/rebecano) |

O modelo de fraude vem do Projeto 3 da equipe: [banco-elas-tech-8](https://github.com/estrmrnd/banco-elas-tech-8).