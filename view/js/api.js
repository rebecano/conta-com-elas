// =========================================================
// Conta com Elas – comunicação com a API
// Todas as páginas usam estas funções; nenhuma chama fetch direto.
// =========================================================

const API_URL = "https://conta-com-elas-1.onrender.com";
const CHAVE_TOKEN = "token";

class ErroApi extends Error {
    constructor(mensagem, status) {
        super(mensagem);
        this.status = status;
    }
}

const Sessao = {
    salvar(token) {
        localStorage.setItem(CHAVE_TOKEN, token);
    },

    token() {
        return localStorage.getItem(CHAVE_TOKEN);
    },

    sair() {
        localStorage.removeItem(CHAVE_TOKEN);
        window.location.href = "index.html";
    },

    // Lê o conteúdo do JWT (a parte do meio) sem validar a assinatura;
    // quem valida é a API. Aqui serve só para saber o e-mail e o perfil.
    dados() {
        const token = this.token();
        if (!token) return null;
        try {
            const meio = token.split(".")[1].replace(/-/g, "+").replace(/_/g, "/");
            const json = decodeURIComponent(
                atob(meio).split("").map(c => "%" + ("00" + c.charCodeAt(0).toString(16)).slice(-2)).join("")
            );
            const dados = JSON.parse(json);
            if (dados.exp && dados.exp * 1000 < Date.now()) return null;
            return { email: dados.sub, perfil: dados.perfil };
        } catch {
            return null;
        }
    },

    // Chame no começo de toda página protegida.
    exigir(perfil) {
        const dados = this.dados();
        if (!dados) {
            this.sair();
            return null;
        }
        if (perfil && dados.perfil !== perfil) {
            window.location.href = dados.perfil === "ANALISTA" ? "analista.html" : "inicio.html";
            return null;
        }
        return dados;
    }
};

async function requisicao(metodo, caminho, corpo) {
    const cabecalhos = { "Content-Type": "application/json" };
    const token = Sessao.token();
    if (token) cabecalhos.Authorization = `Bearer ${token}`;

    let resposta;
    try {
        resposta = await fetch(API_URL + caminho, {
            method: metodo,
            headers: cabecalhos,
            body: corpo === undefined ? undefined : JSON.stringify(corpo)
        });
    } catch {
        throw new ErroApi("Não foi possível conectar. Tente de novo em instantes.", 0);
    }

    // Token vencido ou inválido: volta para o login
    // (menos na própria tela de login, onde 401 é senha errada)
    if (resposta.status === 401 && token && !caminho.startsWith("/api/auth/")) {
        Sessao.sair();
        throw new ErroApi("Sua sessão terminou. Entre de novo.", 401);
    }

    const texto = await resposta.text();
    let dados = null;
    if (texto) {
        try { dados = JSON.parse(texto); } catch { dados = null; }
    }

    if (!resposta.ok) {
        throw new ErroApi(mensagemDeErro(resposta.status, dados), resposta.status);
    }
    return dados;
}

function mensagemDeErro(status, dados) {
    if (dados && typeof dados.mensagem === "string") return dados.mensagem;
    if (dados && typeof dados.message === "string" && status !== 500) return dados.message;
    if (status === 401) return "E-mail ou senha incorretos.";
    if (status === 403) return "Você não tem permissão para fazer isso.";
    if (status === 404) return "Não encontramos o que você procurou.";
    if (status >= 500) return "Algo deu errado do nosso lado. Tente de novo em instantes.";
    return "Confira os dados e tente de novo.";
}

const Api = {
    // Autenticação
    entrar: (email, senha) => requisicao("POST", "/api/auth/login", { email, senha }),
    cadastrar: dados => requisicao("POST", "/api/auth/cadastro", dados),

    // Cliente logada
    eu: () => requisicao("GET", "/api/clientes/eu"),

    // Contas
    listarContas: () => requisicao("GET", "/api/contas"),
    abrirConta: tipo => requisicao("POST", "/api/contas", { tipo }),
    saldo: contaId => requisicao("GET", `/api/contas/${contaId}/saldo`),
    extrato: contaId => requisicao("GET", `/api/contas/${contaId}/extrato`),

    // Transações
    depositar: (contaId, valor) => requisicao("POST", "/api/transacoes/deposito", { contaId, valor }),
    transferir: dados => requisicao("POST", "/api/transacoes/transferencia", dados),

    // Cofre Delas
    guardarNoCofre: valor => requisicao("POST", "/api/cofre/guardar", { valor }),
    resgatarDoCofre: valor => requisicao("POST", "/api/cofre/resgatar", { valor }),
    cancelarResgate: id => requisicao("POST", `/api/cofre/resgates/${id}/cancelar`),

    // Analista
    transacoesRetidas: () => requisicao("GET", "/api/analista/transacoes-retidas"),
    liberarTransacao: id => requisicao("PUT", `/api/analista/transacoes/${id}/liberar`),
    recusarTransacao: id => requisicao("PUT", `/api/analista/transacoes/${id}/recusar`),

    // Biometria facial (o descritor são os 128 números gerados pelo face-api.js)
    statusBiometria: () => requisicao("GET", "/api/biometria"),
    cadastrarBiometria: (descritor, consentimento) =>
        requisicao("POST", "/api/biometria", { descritor, consentimento }),
    removerBiometria: () => requisicao("DELETE", "/api/biometria"),
    confirmarComBiometria: (transacaoId, descritor) =>
        requisicao("POST", `/api/biometria/transacoes/${transacaoId}/confirmar`, { descritor }),

    // Assistente: POST /api/chat  { "mensagem": "..." }  ->  { "resposta": "..." }
    enviarMensagem: async texto => {
        const dados = await requisicao("POST", "/api/chat", { mensagem: texto });
        return dados.resposta;
    }
};

// Busca as duas contas da cliente logada: { corrente, cofre } (cada uma pode ser null)
async function minhasContas() {
    const contas = await Api.listarContas();
    return {
        corrente: contas.find(c => c.tipo === "CORRENTE") || null,
        cofre: contas.find(c => c.tipo === "POUPANCA") || null
    };
}
