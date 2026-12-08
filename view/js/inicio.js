// Tela inicial: saldos, atalhos e últimas movimentações

const sessao = Sessao.exigir("CLIENTE");
montarEstrutura("inicio", "CLIENTE");

document.getElementById("ic-transferir").innerHTML = Icones.transferir;
document.getElementById("ic-cofre").innerHTML = Icones.cofre;
document.getElementById("ic-depositar").innerHTML = Icones.depositar;
document.getElementById("ic-receber").innerHTML = Icones.receber;
document.getElementById("ic-assistente").innerHTML = Icones.assistente;

const avisoPagina = document.getElementById("aviso-pagina");
let contas = { corrente: null, cofre: null };

// ---------- Mostrar/esconder saldos ----------

let saldosEscondidos = localStorage.getItem("saldos-escondidos") === "sim";
const botaoOlho = document.getElementById("botao-olho");

function atualizarOlho() {
    botaoOlho.setAttribute("aria-pressed", String(saldosEscondidos));
    botaoOlho.querySelector(".so-leitor").textContent = saldosEscondidos ? "Mostrar saldos" : "Esconder saldos";
    document.getElementById("icone-olho").innerHTML = saldosEscondidos ? Icones.olhoFechado : Icones.olho;
}

botaoOlho.addEventListener("click", () => {
    saldosEscondidos = !saldosEscondidos;
    localStorage.setItem("saldos-escondidos", saldosEscondidos ? "sim" : "nao");
    atualizarOlho();
    renderizarSaldos();
});

function valorSaldo(valor) {
    return saldosEscondidos
        ? '<span class="oculto-valor" aria-label="Saldo escondido">R$ ••••</span>'
        : moeda(valor);
}

// ---------- Saldos ----------

function renderizarSaldos() {
    const corrente = document.getElementById("corrente-conteudo");
    const cofre = document.getElementById("cofre-conteudo");

    if (contas.corrente) {
        corrente.innerHTML = `
            <p class="rotulo">Saldo disponível</p>
            <p class="valor-grande">${valorSaldo(contas.corrente.saldo)}</p>
            <p class="texto-secundario">Conta ${escaparHtml(contas.corrente.numero)}</p>`;
    } else {
        corrente.innerHTML = `
            <p class="texto-secundario">${avisoSemConta("CORRENTE")}</p>
            <button type="button" class="botao botao-claro" data-abrir="CORRENTE">Ativar minha conta</button>`;
    }

    if (contas.cofre) {
        cofre.innerHTML = `
            <a class="linha-link" href="cofre.html">
                <span class="simbolo simbolo-pequeno">${Simbolos.cofre}</span>
                <span class="linha-link-texto">
                    <span class="rotulo">Cofre Delas</span>
                    <span class="valor-medio bloco-linha">${valorSaldo(contas.cofre.saldo)}</span>
                    <span class="texto-secundario">Guardado com proteção contra golpes</span>
                </span>
                ${Icones.seta}
            </a>`;
    } else {
        cofre.innerHTML = `
            <h2>Cofre Delas</h2>
            <p class="texto-secundario">Guarde a sua reserva com uma proteção extra: resgates grandes levam 24 horas, tempo para perceber um golpe.</p>
            <a class="botao" href="cofre.html">Conhecer o Cofre</a>`;
    }

    document.querySelectorAll("[data-abrir]").forEach(botao =>
        botao.addEventListener("click", () => abrirConta(botao, botao.dataset.abrir)));
}

async function abrirConta(botao, tipo) {
    limparAviso(avisoPagina);
    try {
        await comBotaoOcupado(botao, "Abrindo...", () => Api.abrirConta(tipo));
        await carregar();
    } catch (erro) {
        mostrarAviso(avisoPagina, erro.message);
    }
}

// ---------- Saudação com o primeiro nome ----------

async function carregarSaudacao() {
    try {
        const cliente = await Api.eu();
        const primeiroNome = (cliente.nome || "").trim().split(/\s+/)[0];
        if (primeiroNome) {
            document.getElementById("saudacao").innerHTML =
                `Olá, ${escaparHtml(primeiroNome)}<span class="ponto">.</span>`;
        }
    } catch {
        // se falhar, fica só "Olá."
    }
}

// ---------- Convite para ativar o reconhecimento facial ----------

async function carregarSeguranca() {
    document.getElementById("ic-seguranca").innerHTML = Icones.rosto.replace('stroke="currentColor"', 'stroke="#FFFFFF"');
    document.getElementById("ic-seta-seguranca").innerHTML = Icones.seta;
    try {
        const { cadastrada } = await Api.statusBiometria();
        document.getElementById("card-seguranca").classList.toggle("escondido", cadastrada);
    } catch {
        // sem a rota de biometria, o convite simplesmente não aparece
    }
}

// ---------- Carregamento ----------

async function carregar() {
    try {
        contas = await minhasContas();

        // A conta é aberta automaticamente: se ainda não existir (cliente antiga), abre agora
        if (!contas.corrente) {
            try {
                await Api.abrirConta("CORRENTE");
                contas = await minhasContas();
            } catch {
                // se falhar, a tela mostra o botão "Ativar minha conta"
            }
        }

        renderizarSaldos();

        const lista = document.getElementById("lista-movimentacoes");
        if (contas.corrente) {
            const extrato = await Api.extrato(contas.corrente.id);
            renderizarMovimentacoes(lista, extrato, contas.corrente);
        } else {
            lista.innerHTML = '<li class="vazio">Ative a sua conta para começar.</li>';
        }
    } catch (erro) {
        mostrarAviso(avisoPagina, erro.message);
    }
}

// ---------- Depósito ----------

const dialogo = document.getElementById("dialogo-deposito");
const formDeposito = document.getElementById("form-deposito");
const avisoDeposito = document.getElementById("aviso-deposito");

document.getElementById("botao-depositar").addEventListener("click", () => {
    if (!contas.corrente) {
        mostrarAviso(avisoPagina, "Ative a sua conta antes de depositar.");
        return;
    }
    formDeposito.reset();
    limparAviso(avisoDeposito);
    dialogo.showModal();
});

document.getElementById("cancelar-deposito").addEventListener("click", () => dialogo.close());

formDeposito.addEventListener("submit", async evento => {
    evento.preventDefault();
    const valor = lerValor(formDeposito.valor.value);
    if (!(valor > 0)) {
        mostrarAviso(avisoDeposito, "Informe um valor maior que zero.");
        return;
    }
    const botao = formDeposito.querySelector("button[type=submit]");
    try {
        await comBotaoOcupado(botao, "Depositando...", () => Api.depositar(contas.corrente.id, valor));
        dialogo.close();
        mostrarAviso(avisoPagina, `Depósito de ${moeda(valor)} feito.`, "sucesso");
        await carregar();
    } catch (erro) {
        mostrarAviso(avisoDeposito, erro.message);
    }
});

atualizarOlho();
if (sessao) {
    carregarSaudacao();
    carregar();
    carregarSeguranca();
}
