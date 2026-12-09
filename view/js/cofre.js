// Cofre Delas: guardar, resgatar (RN12) e cancelar resgate agendado

const sessao = Sessao.exigir("CLIENTE");
montarEstrutura("cofre", "CLIENTE");

const avisoPagina = document.getElementById("aviso-pagina");
let contas = { corrente: null, cofre: null };
let resgateAgendado = null;

// ---------- Abas ----------

const abas = [document.getElementById("aba-guardar"), document.getElementById("aba-resgatar")];

function selecionarAba(aba) {
    abas.forEach(a => {
        const ativa = a === aba;
        a.setAttribute("aria-selected", String(ativa));
        a.tabIndex = ativa ? 0 : -1;
        document.getElementById(a.getAttribute("aria-controls")).classList.toggle("escondido", !ativa);
    });
    aba.focus();
}

abas.forEach((aba, i) => {
    aba.addEventListener("click", () => selecionarAba(aba));
    aba.addEventListener("keydown", e => {
        if (e.key === "ArrowRight" || e.key === "ArrowLeft") selecionarAba(abas[(i + 1) % abas.length]);
    });
});

// ---------- Apresentação do Cofre ----------
// Aparece antes de abrir o Cofre (modo "abrir") e pelo botão "?" (modo "rever").

const PassosApresentacao = [
    {
        titulo: "Sua reserva em um espaço protegido.",
        texto: "O Cofre Delas é um espaço separado da sua conta digital, destinado à sua reserva. Os valores guardados entram na hora e podem ser consultados a qualquer momento."
    },
    {
        titulo: "Resgates acima da metade têm prazo de 24 horas.",
        texto: "Resgates de até metade do saldo do Cofre são concluídos na hora. Valores acima disso ficam reservados e são liberados em 24 horas. Nesse período, você pode cancelar a operação, o que protege a sua reserva contra golpes que exploram a pressa."
    }
];

const apresentacao = document.getElementById("apresentacao");
const principal = document.getElementById("cofre-principal");
const botaoAvancar = document.getElementById("apresentacao-avancar");
const botaoVoltar = document.getElementById("apresentacao-voltar");
const avisoApresentacao = document.getElementById("aviso-apresentacao");
let passoAtual = 0;
let modoApresentacao = "abrir";

document.getElementById("pontos-passo").innerHTML = PassosApresentacao.map(() => "<span></span>").join("");

function mostrarPassoApresentacao(indice, focar = true) {
    passoAtual = indice;
    const passo = PassosApresentacao[indice];
    const ultimo = indice === PassosApresentacao.length - 1;

    document.getElementById("apresentacao-passo").textContent = `Passo ${indice + 1} de ${PassosApresentacao.length}`;
    document.getElementById("apresentacao-titulo").textContent = passo.titulo;
    document.getElementById("apresentacao-texto").textContent = passo.texto;
    document.querySelectorAll("#pontos-passo span").forEach((p, i) => p.classList.toggle("ativo", i === indice));

    botaoVoltar.classList.toggle("escondido", indice === 0);
    botaoAvancar.textContent = ultimo ? (modoApresentacao === "abrir" ? "Abrir meu Cofre" : "Entendi") : "Continuar";
    document.getElementById("apresentacao-sair").textContent = modoApresentacao === "abrir" ? "Agora não" : "Fechar";

    // Leva o foco para o título, para o leitor de tela anunciar o novo passo
    if (focar) document.getElementById("apresentacao-titulo").focus();
}

function abrirApresentacao(modo, focar = true) {
    modoApresentacao = modo;
    limparAviso(avisoApresentacao);
    principal.classList.add("escondido");
    apresentacao.classList.remove("escondido");
    mostrarPassoApresentacao(0, focar);
}

function fecharApresentacao() {
    apresentacao.classList.add("escondido");
    principal.classList.remove("escondido");
    document.getElementById("botao-ajuda").focus();
}

botaoVoltar.addEventListener("click", () => mostrarPassoApresentacao(passoAtual - 1));

botaoAvancar.addEventListener("click", async () => {
    if (passoAtual < PassosApresentacao.length - 1) {
        mostrarPassoApresentacao(passoAtual + 1);
        return;
    }
    if (modoApresentacao === "rever") {
        fecharApresentacao();
        return;
    }
    // Último passo no modo "abrir": abre o Cofre de verdade
    try {
        await comBotaoOcupado(botaoAvancar, "Abrindo...", () => Api.abrirConta("POUPANCA"));
        fecharApresentacao();
        mostrarAviso(avisoPagina, "Seu Cofre Delas está pronto. Comece guardando um valor.", "sucesso");
        await carregar();
    } catch (erro) {
        mostrarAviso(avisoApresentacao, erro.message);
    }
});

document.getElementById("apresentacao-sair").addEventListener("click", () => {
    if (modoApresentacao === "abrir") window.location.href = "inicio.html";
    else fecharApresentacao();
});

document.getElementById("botao-ajuda").addEventListener("click", () => abrirApresentacao("rever"));

// Esc fecha a apresentação no modo "rever"
document.addEventListener("keydown", e => {
    if (e.key === "Escape" && modoApresentacao === "rever" && !apresentacao.classList.contains("escondido")) {
        fecharApresentacao();
    }
});

// ---------- Carregamento ----------

async function carregar() {
    try {
        contas = await minhasContas();

        // Ainda não tem Cofre: mostra a apresentação, que termina com o botão de abrir
        if (!contas.cofre) {
            abrirApresentacao("abrir", false);
            return;
        }

        document.getElementById("saldo-cofre").textContent = moeda(contas.cofre.saldo);
        document.getElementById("saldo-corrente").textContent = contas.corrente
            ? `Saldo disponível na conta digital: ${moeda(contas.corrente.saldo)}`
            : avisoSemConta("CORRENTE");

        const extrato = await Api.extrato(contas.cofre.id);
        resgateAgendado = extrato.find(t => t.tipo === "RESGATAR_COFRE" && t.status === "AGENDADA") || null;
        renderizarAgendado();
        renderizarResumoMes(extrato);
        renderizarMovimentacoes(document.getElementById("lista-movimentacoes"), extrato, contas.cofre);
        atualizarPrevisao();
    } catch (erro) {
        mostrarAviso(avisoPagina, erro.message);
    }
}

// Quanto entrou e saiu do Cofre no mês atual (com base nas últimas movimentações)
function renderizarResumoMes(extrato) {
    const hoje = new Date();
    const doMes = extrato.filter(t => {
        const data = new Date(t.dataHora);
        return t.status === "CONCLUIDA" && data.getMonth() === hoje.getMonth() && data.getFullYear() === hoje.getFullYear();
    });
    const soma = tipo => doMes.filter(t => t.tipo === tipo).reduce((total, t) => total + Number(t.valor), 0);
    const mes = hoje.toLocaleDateString("pt-BR", { month: "long" });

    document.getElementById("resumo-mes").innerHTML = `
        <div>
            <span class="texto-secundario">Guardado em ${mes}</span>
            <strong class="valor-medio entrada">${moeda(soma("GUARDAR_COFRE"))}</strong>
        </div>
        <div>
            <span class="texto-secundario">Resgatado em ${mes}</span>
            <strong class="valor-medio">${moeda(soma("RESGATAR_COFRE"))}</strong>
        </div>`;
}

function renderizarAgendado() {
    const card = document.getElementById("card-agendado");
    card.classList.toggle("escondido", !resgateAgendado);
    if (!resgateAgendado) return;

    document.getElementById("resumo-agendado").innerHTML = `
        <div><dt>Valor</dt><dd class="valor">${moeda(resgateAgendado.valor)}</dd></div>
        <div><dt>Cai na sua conta em</dt><dd>${dataHora(resgateAgendado.dataLiberacao)}</dd></div>
        <div><dt>Pedido em</dt><dd>${dataHora(resgateAgendado.dataHora)}</dd></div>`;
}

// ---------- Guardar ----------

const formGuardar = document.getElementById("form-guardar");
const avisoGuardar = document.getElementById("aviso-guardar");

formGuardar.addEventListener("submit", async evento => {
    evento.preventDefault();
    limparAviso(avisoGuardar);
    const valor = lerValor(formGuardar.valor.value);

    if (!contas.corrente) return mostrarAviso(avisoGuardar, avisoSemConta("CORRENTE"));
    if (!(valor > 0)) return mostrarAviso(avisoGuardar, "Informe um valor maior que zero.");
    if (valor > Number(contas.corrente.saldo)) return mostrarAviso(avisoGuardar, "O valor é maior que o saldo disponível na conta.");

    const botao = formGuardar.querySelector("button[type=submit]");
    try {
        await comBotaoOcupado(botao, "Guardando...", () => Api.guardarNoCofre(valor));
        formGuardar.reset();
        mostrarAviso(avisoPagina, `${moeda(valor)} guardados no Cofre.`, "sucesso");
        await carregar();
    } catch (erro) {
        mostrarAviso(avisoGuardar, erro.message);
    }
});

// ---------- Resgatar ----------

const formResgatar = document.getElementById("form-resgatar");
const avisoResgatar = document.getElementById("aviso-resgatar");
const previsao = document.getElementById("previsao-resgate");

// Avisa, antes de enviar, se o resgate vai ser agendado (mais de 50% do Cofre)
function atualizarPrevisao() {
    const valor = lerValor(formResgatar.valor.value);
    const saldo = Number(contas.cofre?.saldo || 0);
    if (!(valor > 0) || !saldo) {
        previsao.textContent = `Vai para o saldo da sua conta. Até ${moeda(saldo / 2)} cai na hora.`;
    } else if (valor > saldo / 2) {
        previsao.textContent = "Esse valor é mais da metade do Cofre: o resgate será agendado e cai em 24 horas.";
    } else {
        previsao.textContent = "Esse valor cai na hora na sua conta.";
    }
}

formResgatar.valor.addEventListener("input", atualizarPrevisao);

formResgatar.addEventListener("submit", async evento => {
    evento.preventDefault();
    limparAviso(avisoResgatar);
    const valor = lerValor(formResgatar.valor.value);

    if (!(valor > 0)) return mostrarAviso(avisoResgatar, "Informe um valor maior que zero.");
    if (valor > Number(contas.cofre.saldo)) return mostrarAviso(avisoResgatar, "O valor é maior que o saldo do Cofre.");
    if (resgateAgendado) return mostrarAviso(avisoResgatar, "Já existe um resgate agendado. Aguarde a liberação ou cancele antes de pedir outro.");

    const botao = formResgatar.querySelector("button[type=submit]");
    try {
        const t = await comBotaoOcupado(botao, "Resgatando...", () => Api.resgatarDoCofre(valor));
        formResgatar.reset();
        if (t.status === "AGENDADA") {
            mostrarAviso(avisoPagina, `Resgate de ${moeda(valor)} agendado para ${dataHora(t.dataLiberacao)}. Se não foi você, cancele.`, "alerta");
        } else {
            mostrarAviso(avisoPagina, `${moeda(valor)} resgatados para a sua conta.`, "sucesso");
        }
        await carregar();
    } catch (erro) {
        mostrarAviso(avisoResgatar, erro.message);
    }
});

// ---------- Cancelar resgate agendado ----------

document.getElementById("botao-cancelar").addEventListener("click", async evento => {
    if (!resgateAgendado) return;
    if (!confirm(`Cancelar o resgate de ${moeda(resgateAgendado.valor)}? O valor volta para o Cofre.`)) return;
    try {
        await comBotaoOcupado(evento.currentTarget, "Cancelando...", () => Api.cancelarResgate(resgateAgendado.id));
        mostrarAviso(avisoPagina, "Resgate cancelado. O valor voltou para o Cofre.", "sucesso");
        await carregar();
    } catch (erro) {
        mostrarAviso(avisoPagina, erro.message);
    }
});

if (sessao) carregar();
