// Tela de entrada: login e cadastro

// Quem já está logada vai direto para a sua tela
const sessaoAtual = Sessao.dados();
if (sessaoAtual) irParaInicio(sessaoAtual.perfil);

function irParaInicio(perfil) {
    window.location.href = perfil === "ANALISTA" ? "analista.html" : "inicio.html";
}

// ---------- Abas (com teclado: setas esquerda e direita) ----------

const abas = [document.getElementById("aba-entrar"), document.getElementById("aba-criar")];

function selecionarAba(aba) {
    abas.forEach(a => {
        const ativa = a === aba;
        a.setAttribute("aria-selected", String(ativa));
        a.tabIndex = ativa ? 0 : -1;
        document.getElementById(a.getAttribute("aria-controls")).classList.toggle("escondido", !ativa);
    });
    aba.focus();
}

abas.forEach((aba, indice) => {
    aba.addEventListener("click", () => selecionarAba(aba));
    aba.addEventListener("keydown", evento => {
        if (evento.key === "ArrowRight" || evento.key === "ArrowLeft") {
            selecionarAba(abas[(indice + 1) % abas.length]);
        }
    });
});

// ---------- Entrar ----------

async function entrar(email, senha, depoisDoLogin) {
    const resposta = await Api.entrar(email, senha);
    Sessao.salvar(resposta.token);
    if (depoisDoLogin) await depoisDoLogin();
    irParaInicio(Sessao.dados()?.perfil);
}

// Banco digital: a conta já nasce com o cadastro (no backend, tipo CORRENTE)
async function abrirContaDigital() {
    try {
        await Api.abrirConta("CORRENTE");
    } catch {
        // se falhar, o Início tenta de novo e mostra o botão "Ativar minha conta"
    }
}

const formEntrar = document.getElementById("form-entrar");
const avisoEntrar = document.getElementById("aviso-entrar");

formEntrar.addEventListener("submit", async evento => {
    evento.preventDefault();
    limparAviso(avisoEntrar);

    const email = formEntrar.email.value.trim();
    const senha = formEntrar.senha.value;
    if (!email || !senha) {
        mostrarAviso(avisoEntrar, "Preencha o e-mail e a senha.");
        return;
    }

    const botao = formEntrar.querySelector("button[type=submit]");
    try {
        await comBotaoOcupado(botao, "Entrando...", () => entrar(email, senha));
    } catch (erro) {
        mostrarAviso(avisoEntrar, erro.status === 401 ? "E-mail ou senha incorretos." : erro.message);
    }
});

// ---------- Criar conta ----------

const formCriar = document.getElementById("form-criar");
const avisoCriar = document.getElementById("aviso-criar");

formCriar.addEventListener("submit", async evento => {
    evento.preventDefault();
    limparAviso(avisoCriar);

    const dados = {
        nome: formCriar.nome.value.trim(),
        cpf: formCriar.cpf.value.replace(/\D/g, ""),
        dataNascimento: formCriar.dataNascimento.value,
        email: formCriar.email.value.trim(),
        senha: formCriar.senha.value
    };

    const problema = validarCadastro(dados);
    if (problema) {
        mostrarAviso(avisoCriar, problema.mensagem);
        formCriar[problema.campo].setAttribute("aria-invalid", "true");
        formCriar[problema.campo].focus();
        return;
    }
    formCriar.querySelectorAll("[aria-invalid]").forEach(c => c.removeAttribute("aria-invalid"));

    const botao = formCriar.querySelector("button[type=submit]");
    try {
        await comBotaoOcupado(botao, "Criando conta...", async () => {
            await Api.cadastrar(dados);
            await entrar(dados.email, dados.senha, abrirContaDigital);
        });
    } catch (erro) {
        mostrarAviso(avisoCriar, erro.message);
    }
});

function validarCadastro(d) {
    if (!d.nome) return { campo: "nome", mensagem: "Informe o seu nome." };
    if (d.cpf.length !== 11) return { campo: "cpf", mensagem: "O CPF precisa ter 11 números." };
    if (!d.dataNascimento) return { campo: "dataNascimento", mensagem: "Informe a data de nascimento." };
    if (!d.email.includes("@")) return { campo: "email", mensagem: "Informe um e-mail válido." };
    if (d.senha.length < 6) return { campo: "senha", mensagem: "A senha precisa ter pelo menos 6 caracteres." };
    return null;
}
