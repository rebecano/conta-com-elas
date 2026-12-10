// Chat com a assistente (Frente 4)

const sessao = Sessao.exigir("CLIENTE");
montarEstrutura("assistente", "CLIENTE");

const chat = document.getElementById("chat");
const form = document.getElementById("form-chat");
const campo = form.mensagem;
const botao = form.querySelector("button[type=submit]");

document.querySelectorAll("[data-avatar-lia]").forEach(el => el.innerHTML = AvatarLia);

// Mensagens da Lia vêm com o avatar ao lado; as da cliente, sozinhas à direita
function adicionarBalao(texto, autora) {
    const balao = document.createElement("div");
    balao.className = `balao balao-${autora}`;
    if (autora === "assistente") {
        balao.appendChild(formatarResposta(texto));
    } else {
        balao.textContent = texto;
    }

    let elemento = balao;
    if (autora === "assistente") {
        elemento = document.createElement("div");
        elemento.className = "linha-lia";
        elemento.innerHTML = `<span class="linha-lia-avatar">${AvatarLia}</span>`;
        elemento.appendChild(balao);
    }
    chat.appendChild(elemento);
    rolarParaMensagem(elemento);
    return elemento;
}

// ---------- Formatação das respostas da Lia ----------
// O modelo às vezes responde em Markdown (tabelas, listas, **negrito**). Aqui o texto vira
// parágrafos e listas simples. Tudo é montado com textContent: nenhum HTML vindo do modelo
// é interpretado.

const ehLinhaDeTabela = linha => /^\s*\|.*\|\s*$/.test(linha);
const ehSeparadorDeTabela = linha => /^\s*\|?[\s:|-]+\|?\s*$/.test(linha) && linha.includes("-");
const itemDeLista = linha => linha.match(/^\s*(?:[-*•]|\d+[.)])\s+(.*)$/);

// Texto com **negrito** vira nós de texto e <strong>, sem innerHTML
function textoComNegrito(texto) {
    const fragmento = document.createDocumentFragment();
    texto.replace(/^#+\s*/, "").split(/(\*\*[^*]+\*\*)/).forEach(parte => {
        if (!parte) return;
        if (parte.startsWith("**") && parte.endsWith("**")) {
            const forte = document.createElement("strong");
            forte.textContent = parte.slice(2, -2);
            fragmento.appendChild(forte);
        } else {
            fragmento.appendChild(document.createTextNode(parte.replace(/\*\*/g, "")));
        }
    });
    return fragmento;
}

function formatarResposta(texto) {
    const fragmento = document.createDocumentFragment();
    let lista = null;
    let cabecalho = null;

    const fecharLista = () => { lista = null; cabecalho = null; };
    const novoItem = conteudo => {
        if (!lista) {
            lista = document.createElement("ul");
            lista.className = "lia-lista";
            fragmento.appendChild(lista);
        }
        const item = document.createElement("li");
        item.appendChild(conteudo);
        lista.appendChild(item);
    };

    texto.split("\n").forEach(linha => {
        if (ehLinhaDeTabela(linha)) {
            if (ehSeparadorDeTabela(linha)) return;
            const celulas = linha.trim().replace(/^\||\|$/g, "").split("|").map(c => c.trim());
            // A primeira linha da tabela é o cabeçalho: não vira item, só ajuda a montar os itens
            if (!cabecalho) { cabecalho = celulas; return; }
            // Coluna "Valor (R$)": o número vira "R$ 200,00"
            const valores = celulas.map((c, i) =>
                /R\$/.test(cabecalho[i] || "") && c && !c.includes("R$") ? `R$ ${c}` : c);
            novoItem(textoComNegrito(valores.filter(Boolean).join(" · ")));
            return;
        }
        const item = itemDeLista(linha);
        if (item) { novoItem(textoComNegrito(item[1])); return; }

        fecharLista();
        if (!linha.trim()) return;
        const paragrafo = document.createElement("p");
        paragrafo.appendChild(textoComNegrito(linha.trim()));
        fragmento.appendChild(paragrafo);
    });
    return fragmento;
}

// "Lia está digitando": três pontinhos animados (o texto fica para leitores de tela)
function adicionarDigitando() {
    const linha = adicionarBalao("", "assistente");
    const balao = linha.querySelector(".balao");
    balao.classList.add("balao-digitando");
    balao.innerHTML = '<span></span><span></span><span></span><span class="so-leitor">Lia está digitando</span>';
    return linha;
}

// Desce a página até a mensagem nova. O campo de envio fica fixo embaixo, então rolamos
// até o fim da página; se a resposta for maior que a tela, mostramos o começo dela.
function rolarParaMensagem(balao) {
    requestAnimationFrame(() => {
        const espacoUtil = window.innerHeight - 220;
        if (balao.offsetHeight > espacoUtil) {
            const topo = balao.getBoundingClientRect().top + window.scrollY - 100;
            window.scrollTo({ top: topo, behavior: "smooth" });
        } else {
            window.scrollTo({ top: document.documentElement.scrollHeight, behavior: "smooth" });
        }
    });
}

async function enviar(texto) {
    texto = texto.trim();
    if (!texto) return;

    adicionarBalao(texto, "cliente");
    campo.value = "";
    botao.disabled = true;
    document.getElementById("sugestoes").classList.add("escondido");

    const digitando = adicionarDigitando();

    try {
        const resposta = await Api.enviarMensagem(texto);
        digitando.remove();
        adicionarBalao(resposta || "Desculpe, não consegui responder agora.", "assistente");
    } catch (erro) {
        digitando.remove();
        const texto404 = "A assistente ainda não está disponível. Tente de novo mais tarde.";
        adicionarBalao(erro.status === 404 ? texto404 : erro.message, "assistente");
    } finally {
        botao.disabled = false;
        campo.focus();
    }
}

form.addEventListener("submit", evento => {
    evento.preventDefault();
    enviar(campo.value);
});

// Enter envia; Shift + Enter quebra a linha
campo.addEventListener("keydown", evento => {
    if (evento.key === "Enter" && !evento.shiftKey) {
        evento.preventDefault();
        enviar(campo.value);
    }
});

document.querySelectorAll(".sugestao").forEach(b =>
    b.addEventListener("click", () => enviar(b.textContent)));
