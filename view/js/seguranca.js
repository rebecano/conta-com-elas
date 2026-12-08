// Segurança: cadastro, novo cadastro e remoção do reconhecimento facial

const sessao = Sessao.exigir("CLIENTE");
montarEstrutura("seguranca", "CLIENTE");

document.getElementById("ic-rosto").innerHTML = Icones.rosto.replace('stroke="currentColor"', 'stroke="#FFFFFF"');

const avisoPagina = document.getElementById("aviso-pagina");
const consentimento = document.getElementById("consentimento");
const botaoCadastrar = document.getElementById("botao-cadastrar");

function mostrarEstado(cadastrada) {
    document.getElementById("status-facial").innerHTML = cadastrada
        ? '<span class="selo selo-CONCLUIDA">Ativo</span>'
        : '<span class="selo selo-CANCELADA">Inativo</span>';
    document.getElementById("area-cadastro").classList.toggle("escondido", cadastrada);
    document.getElementById("area-ativa").classList.toggle("escondido", !cadastrada);
}

async function carregar() {
    try {
        const { cadastrada } = await Api.statusBiometria();
        mostrarEstado(cadastrada);
    } catch (erro) {
        mostrarAviso(avisoPagina, erro.message);
    }
}

consentimento.addEventListener("change", () => {
    botaoCadastrar.disabled = !consentimento.checked;
});

async function cadastrar() {
    limparAviso(avisoPagina);
    const descritor = await Biometria.capturarComJanela(
        "Cadastrar rosto",
        "Olhe para a câmera, em um lugar bem iluminado, sem óculos escuros ou boné."
    );
    if (!descritor) return;
    try {
        await Api.cadastrarBiometria(descritor, true);
        mostrarAviso(avisoPagina, "Rosto cadastrado. Por segurança, ele passa a valer para confirmar transferências daqui a 24 horas.", "sucesso");
        consentimento.checked = false;
        botaoCadastrar.disabled = true;
        mostrarEstado(true);
    } catch (erro) {
        mostrarAviso(avisoPagina, erro.message);
    }
}

botaoCadastrar.addEventListener("click", cadastrar);

document.getElementById("botao-recadastrar").addEventListener("click", () => {
    // Cadastrar de novo também exige o consentimento
    mostrarEstado(false);
    consentimento.focus();
});

document.getElementById("botao-remover").addEventListener("click", async evento => {
    if (!confirm("Apagar os seus dados biométricos? Você não poderá confirmar transferências com o rosto até cadastrar de novo.")) return;
    try {
        await comBotaoOcupado(evento.currentTarget, "Apagando...", () => Api.removerBiometria());
        mostrarAviso(avisoPagina, "Seus dados biométricos foram apagados.", "sucesso");
        mostrarEstado(false);
    } catch (erro) {
        mostrarAviso(avisoPagina, erro.message);
    }
});

if (sessao) carregar();
