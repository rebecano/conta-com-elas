// Chat com a assistente (Frente 4)

const sessao = Sessao.exigir("CLIENTE");
montarEstrutura("assistente", "CLIENTE");

const chat = document.getElementById("chat");
const form = document.getElementById("form-chat");
const campo = form.mensagem;
const botao = form.querySelector("button[type=submit]");

function adicionarBalao(texto, autora) {
    const balao = document.createElement("div");
    balao.className = `balao balao-${autora}`;
    balao.textContent = texto;   // textContent: nunca interpretar HTML vindo do modelo
    chat.appendChild(balao);
    balao.scrollIntoView({ behavior: "smooth", block: "end" });
    return balao;
}

async function enviar(texto) {
    texto = texto.trim();
    if (!texto) return;

    adicionarBalao(texto, "cliente");
    campo.value = "";
    botao.disabled = true;
    document.getElementById("sugestoes").classList.add("escondido");

    const digitando = adicionarBalao("Digitando...", "assistente");
    digitando.classList.add("balao-digitando");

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
