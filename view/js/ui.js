// =========================================================
// Conta com Elas – peças de interface compartilhadas
// =========================================================

// ---------- Ícones (SVG de traço simples) ----------

const tracoSvg = 'fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" focusable="false"';

const Icones = {
    inicio: `<svg viewBox="0 0 24 24" ${tracoSvg}><path d="M3 11l9-7 9 7"/><path d="M5 10v10h14V10"/><path d="M10 20v-6h4v6"/></svg>`,
    transferir: `<svg viewBox="0 0 24 24" ${tracoSvg}><path d="M4 8h14"/><path d="M14 4l4 4-4 4"/><path d="M20 16H6"/><path d="M10 12l-4 4 4 4"/></svg>`,
    cofre: `<svg viewBox="0 0 24 24" ${tracoSvg}><rect x="3" y="4" width="18" height="16" rx="3"/><circle cx="12" cy="12" r="4"/><path d="M12 8v1.5"/><path d="M7 20v1.5M17 20v1.5"/></svg>`,
    receber: `<svg viewBox="0 0 24 24" ${tracoSvg}><rect x="3" y="3" width="7" height="7" rx="1"/><rect x="14" y="3" width="7" height="7" rx="1"/><rect x="3" y="14" width="7" height="7" rx="1"/><path d="M14 14h3v3h-3zM20 14v.01M14 20h.01M17 20h4v-3"/></svg>`,
    assistente: `<svg viewBox="0 0 24 24" ${tracoSvg}><path d="M21 12a8 8 0 0 1-11.6 7.1L4 20l1-4.6A8 8 0 1 1 21 12z"/><path d="M9.5 12h.01M13 12h.01M16.5 12h.01"/></svg>`,
    analise: `<svg viewBox="0 0 24 24" ${tracoSvg}><path d="M12 3l8 3v6c0 4.5-3.4 8.2-8 9-4.6-.8-8-4.5-8-9V6z"/><path d="M9 12l2 2 4-4"/></svg>`,
    seguranca: `<svg viewBox="0 0 24 24" ${tracoSvg}><path d="M12 3l8 3v6c0 4.5-3.4 8.2-8 9-4.6-.8-8-4.5-8-9V6z"/><path d="M9 12l2 2 4-4"/></svg>`,
    rosto: `<svg viewBox="0 0 24 24" ${tracoSvg}><path d="M4 8V6a2 2 0 0 1 2-2h2M16 4h2a2 2 0 0 1 2 2v2M20 16v2a2 2 0 0 1-2 2h-2M8 20H6a2 2 0 0 1-2-2v-2"/><path d="M9 10h.01M15 10h.01"/><path d="M9.5 15a3.5 3.5 0 0 0 5 0"/></svg>`,
    sair: `<svg viewBox="0 0 24 24" ${tracoSvg}><path d="M15 4h3a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-3"/><path d="M10 17l-5-5 5-5"/><path d="M5 12h11"/></svg>`,
    olho: `<svg viewBox="0 0 24 24" ${tracoSvg}><path d="M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7S2 12 2 12z"/><circle cx="12" cy="12" r="3"/></svg>`,
    olhoFechado: `<svg viewBox="0 0 24 24" ${tracoSvg}><path d="M3 3l18 18"/><path d="M10.6 5.1A10.4 10.4 0 0 1 12 5c6.4 0 10 7 10 7a17 17 0 0 1-3.2 4.1M6.6 6.6A17.4 17.4 0 0 0 2 12s3.6 7 10 7a9.9 9.9 0 0 0 5.4-1.6"/><path d="M9.9 9.9a3 3 0 0 0 4.2 4.2"/></svg>`,
    depositar: `<svg viewBox="0 0 24 24" ${tracoSvg}><path d="M12 5v14M5 12h14"/></svg>`,
    sucesso: `<svg viewBox="0 0 24 24" ${tracoSvg}><path d="M5 12.5l4.5 4.5L19 7.5"/></svg>`,
    relogio: `<svg viewBox="0 0 24 24" ${tracoSvg}><circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/></svg>`,
    bloqueio: `<svg viewBox="0 0 24 24" ${tracoSvg}><circle cx="12" cy="12" r="9"/><path d="M5.7 5.7l12.6 12.6"/></svg>`,
    entrada: `<svg viewBox="0 0 24 24" ${tracoSvg}><path d="M17 7L7 17"/><path d="M15 17H7V9"/></svg>`,
    saida: `<svg viewBox="0 0 24 24" ${tracoSvg}><path d="M7 17L17 7"/><path d="M9 7h8v8"/></svg>`,
    seta: `<svg viewBox="0 0 24 24" ${tracoSvg} class="seta"><path d="M9 6l6 6-6 6"/></svg>`,
    copiar: `<svg viewBox="0 0 24 24" ${tracoSvg}><rect x="9" y="9" width="12" height="12" rx="2"/><path d="M5 15V5a2 2 0 0 1 2-2h10"/></svg>`
};

// ---------- Desenhos da marca ----------

// Símbolos de produto (dentro de um quadrado índigo)
const Simbolos = {
    // Cofre Delas: o "segredo" do cofre, com o marcador amarelo no topo
    cofre: `<svg viewBox="8 8 48 48" aria-hidden="true" focusable="false"><circle cx="32" cy="32" r="17" fill="none" stroke="#FFFFFF" stroke-width="7"/><circle cx="32" cy="15" r="6" fill="#FFE34F"/></svg>`,
    // Assistente: o "C" da marca
    marca: `<svg viewBox="8 8 48 48" aria-hidden="true" focusable="false"><path d="M44.7 19.3 A18 18 0 1 0 44.7 44.7" fill="none" stroke="#FFFFFF" stroke-width="10"/><circle cx="46" cy="32" r="5.5" fill="#FFE34F"/></svg>`,
    // Lia: rosto abstrato (olhos e sorriso) com a "luz" amarela de assistente ativa.
    // De propósito não é um rosto humano: deixa claro que é uma assistente virtual.
    lia: `<svg viewBox="8 8 48 48" aria-hidden="true" focusable="false"><circle cx="25" cy="29" r="3.6" fill="#FFFFFF"/><circle cx="39" cy="29" r="3.6" fill="#FFFFFF"/><path d="M24 38.5a10 10 0 0 0 16 0" fill="none" stroke="#FFFFFF" stroke-width="4" stroke-linecap="round"/><circle cx="47" cy="17" r="5" fill="#FFE34F"/></svg>`
};

// Avatar redondo da Lia, usado ao lado das mensagens do chat
const AvatarLia = `<svg class="avatar-lia" viewBox="0 0 64 64" aria-hidden="true" focusable="false"><circle cx="32" cy="32" r="32" fill="#3F4AA0"/><circle cx="25" cy="29" r="3.6" fill="#FFFFFF"/><circle cx="39" cy="29" r="3.6" fill="#FFFFFF"/><path d="M24 38.5a10 10 0 0 0 16 0" fill="none" stroke="#FFFFFF" stroke-width="4" stroke-linecap="round"/><circle cx="49" cy="15" r="6" fill="#FFE34F"/></svg>`;

// Desenhos grandes ao fundo dos destaques (atributo data-desenho no .hero)
const Desenhos = {
    marca: `<svg class="hero-desenho" viewBox="0 0 64 64" aria-hidden="true" focusable="false"><path d="M44.7 19.3 A18 18 0 1 0 44.7 44.7" fill="none" stroke="#FFFFFF" stroke-opacity="0.1" stroke-width="10"/><circle cx="46" cy="32" r="5.5" fill="#FFE34F"/></svg>`,
    cofre: `<svg class="hero-desenho" viewBox="0 0 64 64" aria-hidden="true" focusable="false"><circle cx="32" cy="32" r="18" fill="none" stroke="#3F4AA0" stroke-opacity="0.12" stroke-width="8"/><circle cx="32" cy="14" r="6" fill="#3F4AA0" fill-opacity="0.3"/></svg>`
};

// ---------- Formatação ----------

const formatoMoeda = new Intl.NumberFormat("pt-BR", { style: "currency", currency: "BRL" });

function moeda(valor) {
    return formatoMoeda.format(Number(valor || 0));
}

function dataHora(texto) {
    if (!texto) return "";
    const data = new Date(texto);
    if (isNaN(data)) return "";
    return data.toLocaleString("pt-BR", {
        day: "2-digit", month: "2-digit", year: "numeric",
        hour: "2-digit", minute: "2-digit"
    }).replace(",", "");
}

// Converte "1.234,56" ou "1234.56" em número
function lerValor(texto) {
    if (typeof texto !== "string") return Number(texto);
    const limpo = texto.trim().replace(/\s|R\$/g, "");
    const normalizado = limpo.includes(",") ? limpo.replace(/\./g, "").replace(",", ".") : limpo;
    return Number(normalizado);
}

function escaparHtml(texto) {
    return String(texto ?? "").replace(/[&<>"']/g, c => ({
        "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;"
    })[c]);
}

const NomesStatus = {
    CONCLUIDA: "Concluída",
    RETIDA: "Em análise",
    BLOQUEADA: "Bloqueada",
    AGENDADA: "Agendada",
    CANCELADA: "Cancelada"
};

const NomesTipo = {
    DEPOSITO: "Depósito",
    SAQUE: "Saque",
    TRANSFERENCIA: "Transferência",
    GUARDAR_COFRE: "Guardado no Cofre",
    RESGATAR_COFRE: "Resgate do Cofre"
};

const Categorias = [
    ["nao_informada", "Não informar"],
    ["familia", "Família"],
    ["contas", "Contas"],
    ["mercado", "Mercado"],
    ["saude", "Saúde"],
    ["educacao", "Educação"],
    ["transporte", "Transporte"],
    ["lazer", "Lazer"],
    ["salario", "Salário"],
    ["outros", "Outros"]
];

function selo(status) {
    return `<span class="selo selo-${escaparHtml(status)}">${escaparHtml(NomesStatus[status] || status)}</span>`;
}

// ---------- Avisos ----------
// Cada página tem elementos .aviso com role="alert" ou aria-live, para leitores de tela anunciarem.

function mostrarAviso(elemento, mensagem, tipo = "erro") {
    elemento.className = `aviso aviso-${tipo}`;
    elemento.textContent = mensagem;
}

function limparAviso(elemento) {
    elemento.textContent = "";
}

// Desabilita o botão enquanto a ação roda, para evitar clique duplo
async function comBotaoOcupado(botao, textoOcupado, acao) {
    const textoOriginal = botao.textContent;
    botao.disabled = true;
    botao.textContent = textoOcupado;
    try {
        return await acao();
    } finally {
        botao.disabled = false;
        botao.textContent = textoOriginal;
    }
}

// ---------- Acessibilidade: texto maior ----------

function aplicarPreferenciaTexto() {
    const ativo = localStorage.getItem("texto-maior") === "sim";
    document.documentElement.classList.toggle("texto-maior", ativo);
    return ativo;
}

aplicarPreferenciaTexto();

// ---------- Estrutura das páginas logadas ----------

const ItensMenu = {
    CLIENTE: [
        ["inicio", "inicio.html", "Início"],
        ["transferir", "transferir.html", "Transferir"],
        ["cofre", "cofre.html", "Cofre"],
        ["receber", "receber.html", "Receber"],
        ["assistente", "chat.html", "Assistente"]
    ],
    ANALISTA: [
        ["analise", "analista.html", "Análise"]
    ]
};

function montarEstrutura(paginaAtual, perfil) {
    const menu = document.querySelector(".menu");
    const topo = document.querySelector(".topo");
    const textoMaior = aplicarPreferenciaTexto();

    // Os botões "Aa" (texto maior) e "Sair" aparecem no topo (celular) e no rodapé do menu (computador)
    const linkSeguranca = perfil === "CLIENTE" ? `
        <a class="botao-icone ${paginaAtual === "seguranca" ? "ativo" : ""}" href="seguranca.html" title="Segurança"
           ${paginaAtual === "seguranca" ? 'aria-current="page"' : ""}>
            ${Icones.seguranca}<span class="so-leitor">Segurança</span>
        </a>` : "";

    const botoesAcao = linkSeguranca + `
        <button type="button" class="botao-icone acao-texto" aria-pressed="${textoMaior}" title="Aumentar o texto">
            <span aria-hidden="true">Aa</span><span class="so-leitor">Aumentar o tamanho do texto</span>
        </button>
        <button type="button" class="botao-icone acao-sair" title="Sair">
            ${Icones.sair}<span class="so-leitor">Sair da conta</span>
        </button>`;

    if (menu) {
        const itens = ItensMenu[perfil] || ItensMenu.CLIENTE;
        menu.setAttribute("aria-label", "Menu principal");
        menu.innerHTML = `
            <a class="menu-logo" href="${itens[0][1]}" aria-label="Conta com Elas, página inicial">
                <img src="img/logo.svg" alt="">
            </a>
            <ul style="--colunas: ${itens.length}">
                ${itens.map(([id, href, nome]) => `
                    <li>
                        <a href="${href}" ${id === paginaAtual ? 'aria-current="page"' : ""}>
                            ${Icones[id]}<span>${nome}</span>
                        </a>
                    </li>`).join("")}
            </ul>
            <div class="menu-rodape">
                ${perfil === "CLIENTE" ? `<a href="seguranca.html" ${paginaAtual === "seguranca" ? 'aria-current="page"' : ""}>${Icones.seguranca}<span>Segurança</span></a>` : ""}
                <button type="button" class="acao-texto" aria-pressed="${textoMaior}">
                    <span aria-hidden="true" class="icone-aa">Aa</span>
                    <span>Texto maior</span>
                </button>
                <button type="button" class="acao-sair">${Icones.sair}<span>Sair</span></button>
            </div>`;
    }

    // Balão flutuante da Lia: em todas as páginas da cliente, menos o próprio chat e o início
    // (que já tem o atalho "Assistente")
    if (perfil === "CLIENTE" && !["assistente", "inicio"].includes(paginaAtual)) {
        document.body.insertAdjacentHTML("beforeend", `
            <a class="botao-lia" href="chat.html" title="Fale com a Lia">
                <svg class="botao-lia-rosto" viewBox="14 14 36 36" aria-hidden="true" focusable="false"><circle cx="25" cy="29" r="3.6" fill="#FFFFFF"/><circle cx="39" cy="29" r="3.6" fill="#FFFFFF"/><path d="M24 38.5a10 10 0 0 0 16 0" fill="none" stroke="#FFFFFF" stroke-width="4" stroke-linecap="round"/></svg><span class="botao-lia-texto">Fale com a Lia</span>
                <span class="so-leitor">, assistente virtual</span>
            </a>`);
    }

    if (topo) {
        topo.innerHTML = `
            <img class="logo" src="img/logo.svg" alt="Conta com Elas">
            <div class="topo-acoes">${botoesAcao}</div>`;
    }

    document.querySelectorAll("[data-desenho]").forEach(el =>
        el.insertAdjacentHTML("afterbegin", Desenhos[el.dataset.desenho] || ""));
    document.querySelectorAll("[data-simbolo]").forEach(el => {
        el.innerHTML = Simbolos[el.dataset.simbolo] || "";
    });

    document.querySelectorAll(".acao-sair").forEach(b => b.addEventListener("click", () => Sessao.sair()));
    document.querySelectorAll(".acao-texto").forEach(b => b.addEventListener("click", () => {
        const ativo = localStorage.getItem("texto-maior") !== "sim";
        localStorage.setItem("texto-maior", ativo ? "sim" : "nao");
        aplicarPreferenciaTexto();
        document.querySelectorAll(".acao-texto").forEach(x => x.setAttribute("aria-pressed", String(ativo)));
    }));
}

// Mensagem amigável quando falta a conta (tipo CORRENTE no backend) ou o Cofre (tipo POUPANCA)
function avisoSemConta(tipo) {
    return tipo === "POUPANCA"
        ? "Você ainda não abriu o seu Cofre Delas."
        : "Sua conta ainda não foi ativada.";
}

// ---------- Lista de movimentações (usada no Início e no Cofre) ----------

function ehEntrada(transacao, conta) {
    if (transacao.tipo === "DEPOSITO") return true;
    return transacao.numeroContaDestino === conta.numero && transacao.numeroContaOrigem !== conta.numero;
}

function descricaoMovimentacao(t, conta) {
    const nome = NomesTipo[t.tipo] || t.tipo;
    if (t.tipo === "TRANSFERENCIA") {
        return ehEntrada(t, conta)
            ? `${nome} recebida · ${escaparHtml(t.numeroContaOrigem)}`
            : `${nome} · para ${escaparHtml(t.numeroContaDestino)}`;
    }
    return nome;
}

// Ícone e cor de cada movimentação, pelo status e pelo tipo
function estiloMovimentacao(t, entrada) {
    if (t.status === "BLOQUEADA") return { icone: Icones.bloqueio, classe: "icone-perigo" };
    if (t.status === "RETIDA" || t.status === "AGENDADA") return { icone: Icones.relogio, classe: "icone-alerta" };
    if (t.status === "CANCELADA") return { icone: Icones.bloqueio, classe: "" };
    if (t.tipo === "GUARDAR_COFRE" || t.tipo === "RESGATAR_COFRE") return { icone: Icones.cofre, classe: "icone-cofre" };
    if (t.tipo === "DEPOSITO") return { icone: Icones.depositar, classe: "entrada-icone" };
    if (entrada) return { icone: Icones.entrada, classe: "entrada-icone" };
    return { icone: Icones.saida, classe: "icone-saida" };
}

// "Hoje", "Ontem" ou a data por extenso, para agrupar a lista por dia
function rotuloDia(texto) {
    const data = new Date(texto);
    if (isNaN(data)) return "";
    const hoje = new Date();
    const ontem = new Date(); ontem.setDate(hoje.getDate() - 1);
    if (data.toDateString() === hoje.toDateString()) return "Hoje";
    if (data.toDateString() === ontem.toDateString()) return "Ontem";
    const mesmoAno = data.getFullYear() === hoje.getFullYear();
    return data.toLocaleDateString("pt-BR", { day: "numeric", month: "long", ...(mesmoAno ? {} : { year: "numeric" }) });
}

function hora(texto) {
    const data = new Date(texto);
    return isNaN(data) ? "" : data.toLocaleTimeString("pt-BR", { hour: "2-digit", minute: "2-digit" });
}

function renderizarMovimentacoes(elemento, transacoes, conta) {
    if (!transacoes.length) {
        elemento.innerHTML = '<li class="vazio">Nenhuma movimentação por aqui ainda.</li>';
        return;
    }
    let diaAnterior = null;
    elemento.innerHTML = transacoes.map(t => {
        const entrada = ehEntrada(t, conta);
        const sinal = entrada ? "+" : "−";
        const descricaoValor = `${entrada ? "entrada" : "saída"} de ${moeda(t.valor)}`;
        const estilo = estiloMovimentacao(t, entrada);
        const dia = rotuloDia(t.dataHora);
        const titulo = dia !== diaAnterior ? `<li class="lista-dia">${escaparHtml(dia)}</li>` : "";
        diaAnterior = dia;
        return `${titulo}
            <li class="item">
                <span class="item-icone ${estilo.classe}">${estilo.icone}</span>
                <span class="item-info">
                    <strong>${descricaoMovimentacao(t, conta)}</strong>
                    <span>${hora(t.dataHora)}</span>
                </span>
                <span class="item-valor">
                    <span class="valor ${entrada ? "entrada" : ""}" aria-label="${descricaoValor}">${sinal} ${moeda(t.valor)}</span>
                    ${t.status !== "CONCLUIDA" ? selo(t.status) : ""}
                </span>
            </li>`;
    }).join("");
}
