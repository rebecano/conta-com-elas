// Transferência em três passos: dados, revisão e resultado

const sessao = Sessao.exigir("CLIENTE");
montarEstrutura("transferir", "CLIENTE");

const passos = {
    dados: document.getElementById("passo-dados"),
    revisao: document.getElementById("passo-revisao"),
    resultado: document.getElementById("passo-resultado")
};

const form = document.getElementById("form-transferir");
const avisoDados = document.getElementById("aviso-dados");
const avisoRevisao = document.getElementById("aviso-revisao");

let contaCorrente = null;
let pedido = null;
let ultimaTransacao = null;

form.categoria.innerHTML = Categorias
    .map(([valor, nome]) => `<option value="${valor}">${nome}</option>`).join("");

function mostrarPasso(nome, focar) {
    Object.entries(passos).forEach(([chave, el]) => el.classList.toggle("escondido", chave !== nome));
    // Leva o foco para o título do passo, para o leitor de tela anunciar a mudança
    if (focar) document.getElementById(focar).focus();
}

async function carregarConta() {
    const saldo = document.getElementById("saldo-disponivel");
    try {
        const contas = await minhasContas();
        contaCorrente = contas.corrente;
        saldo.textContent = contaCorrente ? moeda(contaCorrente.saldo) : "Conta não ativada";
        if (!contaCorrente) mostrarAviso(avisoDados, `${avisoSemConta("CORRENTE")} Abra a conta na tela inicial.`, "info");
    } catch (erro) {
        mostrarAviso(avisoDados, erro.message);
    }
}

// ---------- Passo 1 → 2 ----------

form.addEventListener("submit", evento => {
    evento.preventDefault();
    limparAviso(avisoDados);

    const destino = form.destino.value.trim();
    const valor = lerValor(form.valor.value);

    if (!contaCorrente) return mostrarAviso(avisoDados, "Ative a sua conta na tela inicial para transferir.");
    if (!destino) return mostrarAviso(avisoDados, "Informe o número da conta de destino.");
    if (destino === contaCorrente.numero) return mostrarAviso(avisoDados, "A conta de destino precisa ser diferente da sua.");
    if (!(valor > 0)) return mostrarAviso(avisoDados, "Informe um valor maior que zero.");
    if (valor > Number(contaCorrente.saldo)) return mostrarAviso(avisoDados, "O valor é maior que o seu saldo.");

    pedido = {
        contaOrigemId: contaCorrente.id,
        numeroContaDestino: destino,
        valor,
        modalidade: form.modalidade.value,
        categoria: form.categoria.value
    };

    const nomeCategoria = Categorias.find(([v]) => v === pedido.categoria)?.[1];
    document.getElementById("resumo").innerHTML = `
        <div><dt>Para a conta</dt><dd>${escaparHtml(destino)}</dd></div>
        <div><dt>Valor</dt><dd class="valor">${moeda(valor)}</dd></div>
        <div><dt>Como</dt><dd>${pedido.modalidade === "PIX" ? "Pix" : "TED"}</dd></div>
        <div><dt>Categoria</dt><dd>${nomeCategoria}</dd></div>`;

    limparAviso(avisoRevisao);
    mostrarPasso("revisao", "titulo-revisao");
});

document.getElementById("botao-voltar").addEventListener("click", () => mostrarPasso("dados", "destino"));

// ---------- Passo 2 → 3 ----------

document.getElementById("botao-confirmar").addEventListener("click", async evento => {
    limparAviso(avisoRevisao);
    try {
        const transacao = await comBotaoOcupado(evento.currentTarget, "Enviando...", () => Api.transferir(pedido));
        mostrarResultado(transacao);
    } catch (erro) {
        mostrarAviso(avisoRevisao, erro.message);
    }
});

// A probabilidade de fraude NÃO aparece para a cliente: isso ensinaria um golpista a escapar do modelo.
const Resultados = {
    CONCLUIDA: {
        icone: "sucesso",
        titulo: "Transferência feita",
        texto: "O dinheiro já está na conta de destino."
    },
    RETIDA: {
        icone: "relogio",
        titulo: "Transferência em análise",
        texto: "Por segurança, essa transferência precisa ser verificada pela nossa equipe. O valor ficou reservado e não pode ser usado em outra operação até a verificação.",
        aviso: ["alerta", "Se você não reconhece essa transferência, não confirme e fale com a gente."]
    },
    BLOQUEADA: {
        icone: "bloqueio",
        titulo: "Transferência bloqueada",
        texto: "Essa transferência tem sinais de golpe e foi bloqueada. O dinheiro continua na sua conta.",
        aviso: ["erro", "Se alguém pediu essa transferência por telefone ou mensagem, pode ser golpe. Não insista e desligue."]
    }
};

function mostrarResultado(t) {
    ultimaTransacao = t;
    const info = Resultados[t.status] || Resultados.RETIDA;

    passos.resultado.className = `bloco bloco-branco resultado resultado-${t.status}`;
    document.getElementById("resultado-icone").innerHTML = Icones[info.icone];
    document.getElementById("titulo-resultado").textContent = info.titulo;
    document.getElementById("resultado-texto").textContent = info.texto;

    document.getElementById("resultado-resumo").innerHTML = `
        <div><dt>Valor</dt><dd class="valor">${moeda(t.valor)}</dd></div>
        <div><dt>Para a conta</dt><dd>${escaparHtml(t.numeroContaDestino)}</dd></div>
        <div><dt>Situação</dt><dd>${selo(t.status)}</dd></div>
        ${t.motivo ? `<div><dt>Motivo</dt><dd>${escaparHtml(t.motivo)}</dd></div>` : ""}`;

    const aviso = document.getElementById("resultado-aviso");
    if (info.aviso) mostrarAviso(aviso, info.aviso[1], info.aviso[0]);
    else limparAviso(aviso);

    // Biometria (RN10): o botão só aparece para quem já tem o rosto cadastrado.
    // Para quem não tem, nada é mencionado: não ensinamos o caminho a quem invadiu a conta.
    const retida = t.status === "RETIDA";
    document.getElementById("botao-biometria").classList.add("escondido");
    document.getElementById("dica-biometria").classList.add("escondido");
    if (retida) mostrarOpcaoBiometria();

    mostrarPasso("resultado", "titulo-resultado");
}

// ---------- Confirmar com o rosto (RN10) ----------

async function mostrarOpcaoBiometria() {
    try {
        const { cadastrada } = await Api.statusBiometria();
        document.getElementById("botao-biometria").classList.toggle("escondido", !cadastrada);
        document.getElementById("dica-biometria").classList.toggle("escondido", !cadastrada);
    } catch {
        // sem a biometria, a transferência simplesmente segue para a análise
    }
}

document.getElementById("botao-biometria").addEventListener("click", async evento => {
    const aviso = document.getElementById("resultado-aviso");
    const botao = evento.currentTarget;

    try {
        const descritor = await Biometria.capturarComJanela(
            "Confirmar que foi você",
            "Olhe para a câmera para liberar esta transferência."
        );
        if (!descritor) return;

        const transacao = await comBotaoOcupado(botao, "Confirmando...",
            () => Api.confirmarComBiometria(ultimaTransacao.id, descritor));
        mostrarResultado(transacao);
        mostrarAviso(document.getElementById("resultado-aviso"), "Rosto reconhecido. Transferência liberada.", "sucesso");
    } catch (erro) {
        mostrarAviso(aviso, erro.message, "erro");
    }
});

document.getElementById("botao-nova").addEventListener("click", async () => {
    form.reset();
    pedido = null;
    await carregarConta();
    mostrarPasso("dados", "destino");
});

if (sessao) carregarConta();
