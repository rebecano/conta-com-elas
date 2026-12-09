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
    balao.textContent = texto;   // textContent: nunca interpretar HTML vindo do modelo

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
