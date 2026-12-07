// Tela da analista: liberar ou recusar transações retidas

const sessao = Sessao.exigir("ANALISTA");
montarEstrutura("analise", "ANALISTA");

const avisoPagina = document.getElementById("aviso-pagina");
const lista = document.getElementById("lista-retidas");

function textoProbabilidade(p) {
    if (p === null || p === undefined) return "Sem análise (serviço do modelo indisponível)";
    return `${(p * 100).toFixed(0)}%`;
}

async function carregar() {
    try {
        const retidas = await Api.transacoesRetidas();
        if (!retidas.length) {
            lista.innerHTML = '<section class="bloco"><p class="vazio">Nenhuma transação aguardando análise.</p></section>';
            return;
        }
        lista.innerHTML = retidas.map(t => `
            <section class="bloco bloco-branco" aria-labelledby="titulo-${t.id}">
                <div class="card-titulo">
                    <h2 id="titulo-${t.id}">Transação #${t.id}</h2>
                    ${selo(t.status)}
                </div>
                <dl class="resumo">
                    <div><dt>Valor</dt><dd class="valor">${moeda(t.valor)}</dd></div>
                    <div><dt>De</dt><dd>${escaparHtml(t.numeroContaOrigem)}</dd></div>
                    <div><dt>Para</dt><dd>${escaparHtml(t.numeroContaDestino)}</dd></div>
                    <div><dt>Data</dt><dd>${dataHora(t.dataHora)}</dd></div>
                    <div><dt>Probabilidade de fraude</dt><dd>${textoProbabilidade(t.probabilidadeFraude)}</dd></div>
                    ${t.motivo ? `<div><dt>Motivo</dt><dd>${escaparHtml(t.motivo)}</dd></div>` : ""}
                </dl>
                <div class="linha-botoes">
                    <button type="button" class="botao botao-perigo" data-acao="recusar" data-id="${t.id}" data-valor="${t.valor}">Recusar</button>
                    <button type="button" class="botao" data-acao="liberar" data-id="${t.id}" data-valor="${t.valor}">Liberar</button>
                </div>
            </section>`).join("");
    } catch (erro) {
        lista.innerHTML = "";
        mostrarAviso(avisoPagina, erro.message);
    }
}

lista.addEventListener("click", async evento => {
    const botao = evento.target.closest("button[data-acao]");
    if (!botao) return;

    const { acao, id, valor } = botao.dataset;
    const pergunta = acao === "liberar"
        ? `Liberar a transação #${id} de ${moeda(valor)}? O dinheiro vai para a conta de destino.`
        : `Recusar a transação #${id} de ${moeda(valor)}? O dinheiro volta para a conta de origem.`;
    if (!confirm(pergunta)) return;

    limparAviso(avisoPagina);
    try {
        await comBotaoOcupado(botao, acao === "liberar" ? "Liberando..." : "Recusando...", () =>
            acao === "liberar" ? Api.liberarTransacao(id) : Api.recusarTransacao(id));
        mostrarAviso(avisoPagina, `Transação #${id} ${acao === "liberar" ? "liberada" : "recusada"}.`, "sucesso");
        await carregar();
    } catch (erro) {
        mostrarAviso(avisoPagina, erro.message);
    }
});

document.getElementById("botao-atualizar").addEventListener("click", carregar);

if (sessao) carregar();
