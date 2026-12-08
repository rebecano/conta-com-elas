# Front – Conta com Elas

Site da conta digital em HTML, CSS e JavaScript puros (sem framework e sem etapa de build).

## Como rodar

1. Suba o serviço de ML (`ml/`) e a API Java (`backend/`).
2. Nesta pasta:
   ```powershell
   python -m http.server 5500
   ```
3. Abra http://localhost:5500

A API precisa liberar o endereço `http://localhost:5500` no CORS (variável `CORS_ORIGENS`).
O endereço da API fica no topo de `js/api.js` (`API_URL`).

## Telas

| Arquivo | Tela | Perfil |
|---|---|---|
| `index.html` | Entrar e criar conta | todos |
| `inicio.html` | Saldos, atalhos, depósito e últimas movimentações | CLIENTE |
| `transferir.html` | Transferência em 3 passos (dados, revisão, resultado) | CLIENTE |
| `cofre.html` | Cofre Delas: guardar, resgatar e cancelar resgate agendado | CLIENTE |
| `receber.html` | QR code e número da conta para receber | CLIENTE |
| `chat.html` | Assistente | CLIENTE |
| `seguranca.html` | Cadastrar e apagar o reconhecimento facial (com consentimento) | CLIENTE |
| `analista.html` | Liberar ou recusar transações retidas | ANALISTA |

## Organização

```
view/
├── css/estilo.css   → cores, tipografia e componentes
├── js/api.js        → todas as chamadas à API e a sessão (token)
├── js/ui.js         → ícones, formatação, menu e peças comuns
├── js/biometria.js  → câmera e face-api.js (rosto → 128 números)
├── js/<tela>.js     → comportamento de cada tela
└── img/             → logos (colorida e branca), ícone e favicon
```

## Acessibilidade

- HTML semântico, `lang="pt-BR"`, um `h1` por página e rótulo em todos os campos
- Link "Pular para o conteúdo" para quem navega pelo teclado
- Foco visível em todos os elementos e abas que funcionam com as setas do teclado
- Avisos e resultados anunciados por leitores de tela (`role="alert"` e `aria-live`)
- Botão **Aa** para aumentar o texto (a preferência fica salva)
- Botão para esconder os saldos em lugar público
- Respeita a configuração de "reduzir movimento" do sistema
- Cores com contraste adequado; o status nunca depende só da cor (sempre tem texto)
- Widget **VLibras** (governo federal), que traduz o conteúdo para a Libras

## Responsivo

- Celular: uma coluna e menu fixo embaixo, como em apps de banco
- A partir de 900px: menu lateral e cartões lado a lado

## Segurança no front

- A probabilidade de fraude **não aparece para a cliente**, só para a analista
  (mostrar o número ensinaria um golpista a ajustar o valor até passar)
- Textos vindos da API e do chat são inseridos como texto, nunca como HTML
- Sessão vencida (401) leva de volta ao login

## Biometria facial (protótipo)

- O face-api.js roda no navegador e transforma o rosto em 128 números; a imagem nunca é enviada
- O cadastro exige consentimento e fica em **Segurança**; o rosto só vale depois de uma carência (24h), para que quem invadir a conta não consiga cadastrar o próprio rosto e liberar transferências
- Na transferência retida, o botão só aparece para quem já tem o rosto cadastrado (nada é sugerido a quem não tem)
- "Confirmar que fui eu" abre a câmera e envia os números para a API comparar
- A câmera só funciona em `localhost` ou `https`
