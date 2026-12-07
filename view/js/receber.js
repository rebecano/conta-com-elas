// Receber: QR code e número da conta corrente

const sessao = Sessao.exigir("CLIENTE");
montarEstrutura("receber", "CLIENTE");

const avisoPagina = document.getElementById("aviso-pagina");
document.getElementById("ic-copiar").innerHTML = Icones.copiar;

let numero = null;

async function carregar() {
    try {
        const { corrente } = await minhasContas();
        if (!corrente) {
            mostrarAviso(avisoPagina, `${avisoSemConta("CORRENTE")} Abra a conta na tela inicial.`, "info");
            document.getElementById("botao-copiar").disabled = true;
            return;
        }
        numero = corrente.numero;
        document.getElementById("numero-conta").textContent = numero;
        document.getElementById("qrcode").setAttribute("aria-label", `Código QR com o número da conta ${numero}`);

        if (window.QRCode) {
            new QRCode(document.getElementById("qrcode"), {
                text: `contacomelas:conta=${numero}`,
                width: 220,
                height: 220,
                colorDark: "#0F172A",
                colorLight: "#FFFFFF"
            });
        } else {
            document.getElementById("qrcode").classList.add("escondido");
        }
    } catch (erro) {
        mostrarAviso(avisoPagina, erro.message);
    }
}

document.getElementById("botao-copiar").addEventListener("click", async () => {
    if (!numero) return;
    const status = document.getElementById("status-copia");
    try {
        await navigator.clipboard.writeText(numero);
        mostrarAviso(avisoPagina, "Número copiado.", "sucesso");
        status.textContent = "Número copiado.";
    } catch {
        mostrarAviso(avisoPagina, `Não foi possível copiar. O número é ${numero}.`, "info");
    }
});

if (sessao) carregar();
