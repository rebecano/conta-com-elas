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

// ---------- Carregamento ----------

async function carregar() {
    try {
        contas = await minhasContas();

        if (!contas.cofre) {
            document.getElementById("saldo-cofre").textContent = moeda(0);
            document.getElementById("card-operacoes").classList.add("escondido");
            document.getElementById("lista-movimentacoes").innerHTML = "";
            mostrarAviso(avisoPagina, `${avisoSemConta("POUPANCA")} Abra o Cofre na tela inicial.`, "info");
            return;
        }

        document.getElementById("saldo-cofre").textContent = moeda(contas.cofre.saldo);
        document.getElementById("saldo-corrente").textContent = contas.corrente
            ? `Na conta corrente: ${moeda(contas.corrente.saldo)}`
            : avisoSemConta("CORRENTE");

        const extrato = await Api.extrato(contas.cofre.id);
        resgateAgendado = extrato.find(t => t.tipo === "RESGATAR_COFRE" && t.status === "AGENDADA") || null;
        renderizarAgendado();
        renderizarMovimentacoes(document.getElementById("lista-movimentacoes"), extrato, contas.cofre);
        atualizarPrevisao();
    } catch (erro) {
        mostrarAviso(avisoPagina, erro.message);
    }
}

function renderizarAgendado() {
    const card = document.getElementById("card-agendado");
    card.classList.toggle("escondido", !resgateAgendado);
    if (!resgateAgendado) return;

    document.getElementById("resumo-agendado").innerHTML = `
        <div><dt>Valor</dt><dd class="valor">${moeda(resgateAgendado.valor)}</dd></div>
        <div><dt>Cai na conta corrente em</dt><dd>${dataHora(resgateAgendado.dataLiberacao)}</dd></div>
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
    if (valor > Number(contas.corrente.saldo)) return mostrarAviso(avisoGuardar, "O valor é maior que o saldo da conta corrente.");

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
        previsao.textContent = `Vai para a sua conta corrente. Até ${moeda(saldo / 2)} cai na hora.`;
    } else if (valor > saldo / 2) {
        previsao.textContent = "Esse valor é mais da metade do Cofre: o resgate será agendado e cai em 24 horas.";
    } else {
        previsao.textContent = "Esse valor cai na hora na sua conta corrente.";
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
            mostrarAviso(avisoPagina, `${moeda(valor)} resgatados para a conta corrente.`, "sucesso");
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
