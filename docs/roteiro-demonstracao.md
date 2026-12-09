# Roteiro da demonstração

Os dados da demonstração estão em `backend/src/main/resources/data.sql` e são carregados toda vez
que a API sobe (o banco é H2 em memória). Senha de todas as pessoas: **demo123**.

## Antes de começar

Suba os três serviços:

```powershell
# Terminal 1: modelo de fraude
cd ml
.\.venv\Scripts\Activate.ps1
uvicorn api.main:app --reload

# Terminal 2: API Java (tempos curtos para a demonstração)
cd backend
$env:JWT_SECRET="SEU_SEGREDO"
$env:COFRE_ESPERA_MINUTOS="2"
$env:BIOMETRIA_CARENCIA_MINUTOS="1"
.\mvnw.cmd spring-boot:run

# Terminal 3: site
cd view
python -m http.server 5500
```

Abra http://localhost:5500. Para trocar de pessoa, use **Sair** ou uma janela anônima.

**Biometria:** entre como Ana, vá em **Segurança** e cadastre o seu rosto pelo menos 1 minuto antes
da cena 2 (o rosto só vale depois da carência).

## Pessoas

| Quem | E-mail | Perfil | Situação |
|---|---|---|---|
| Ana Souza | ana@demo.com | Cliente | 34 anos, R$ 3.000 na conta e R$ 2.000 no Cofre; já transferiu para a Bia |
| Bia Lima | bia@demo.com | Cliente | Conta 200301; tem uma transferência retida |
| Rafa Costa | rafa@demo.com | Cliente | Conta 300401, aberta há 60 dias |
| Cida Oliveira | cida@demo.com | Cliente | 68 anos; fez 15 operações nas últimas 24 horas |
| Marcos Pereira | marcos@demo.com | Cliente | Conta 500601, aberta há 45 dias |
| Carla Analista | analista@demo.com | Analista | Libera ou recusa transações retidas |

## Cenas

| # | Quem | O que fazer | Resultado esperado | Regra |
|---|---|---|---|---|
| 1 | Ana | Transferir **R$ 100** para **200301** (Bia), Pix, Família | **Transferência feita** (probabilidade ~0) | RN09 a RN11 |
| 2 | Ana | Transferir **R$ 2.700** para **300401** (Rafa) | **Em análise** (probabilidade ~0,40); o valor fica reservado | RN10 |
| 2b | Ana | Na tela do resultado, **Confirmar que fui eu** | Rosto reconhecido → **Transferência feita** | RN10 + biometria |
| 3 | Cida | Transferir **R$ 2.700** para **500601** (Marcos) | **Bloqueada** (probabilidade ~0,63); o dinheiro não sai | RN09 |
| 4 | Ana | Cofre → **Resgatar R$ 500** | Cai na hora (até metade do Cofre) | RN12 |
| 5 | Ana | Cofre → **Resgatar R$ 1.000** | **Agendado**; em 2 minutos cai na conta (ou cancele) | RN12 |
| 6 | Carla | Tela de análise | Vê a transferência retida da Bia (e a da Ana, se não foi confirmada); **Liberar** ou **Recusar** | Perfis |
| 7 | Ana | Assistente: "Qual é o meu saldo?" e "Recebi uma ligação do banco pedindo um Pix. É golpe?" | Responde com o saldo e orienta sobre o golpe | Spring AI + @Tool |

## Por que essas cenas dão esses resultados

As probabilidades foram conferidas com o próprio modelo (`ml/modelo`):

- **Cena 1:** valor pequeno (3% do saldo) para um destino conhecido.
- **Cena 2:** leva 90% do saldo para um destino novo, mas sem outros sinais: o modelo fica em dúvida e pede confirmação.
- **Cena 3:** leva 90% do saldo **e** a conta teve 16 operações em 24 horas. No Projeto 3, a árvore de decisão
  já tinha mostrado o corte em 13,5 operações: os dois sinais juntos formam o padrão de golpe.

Se a ordem das cenas mudar, as probabilidades mudam um pouco, mas continuam na mesma faixa.
