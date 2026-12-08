// =========================================================
// Biometria facial (protótipo) com face-api.js
//
// O rosto é transformado em 128 números (descritor) AQUI no navegador.
// Só esses números vão para a API; a imagem da câmera nunca é enviada nem guardada.
// =========================================================

const FACE_API_MODELOS = "https://cdn.jsdelivr.net/npm/@vladmandic/face-api@1.7.15/model/";

const Biometria = {
    modelosCarregados: false,

    disponivel() {
        return Boolean(window.faceapi && navigator.mediaDevices?.getUserMedia);
    },

    async carregarModelos() {
        if (this.modelosCarregados) return;
        if (!window.faceapi) throw new Error("Não foi possível carregar o reconhecimento facial. Confira a internet.");
        await Promise.all([
            faceapi.nets.tinyFaceDetector.loadFromUri(FACE_API_MODELOS),
            faceapi.nets.faceLandmark68Net.loadFromUri(FACE_API_MODELOS),
            faceapi.nets.faceRecognitionNet.loadFromUri(FACE_API_MODELOS)
        ]);
        this.modelosCarregados = true;
    },

    async abrirCamera(video) {
        const stream = await navigator.mediaDevices.getUserMedia({
            video: { facingMode: "user", width: { ideal: 640 }, height: { ideal: 480 } },
            audio: false
        });
        video.srcObject = stream;
        await video.play();
        return stream;
    },

    fecharCamera(stream) {
        stream?.getTracks().forEach(t => t.stop());
    },

    // Faz 3 leituras do rosto e tira a média: o resultado fica mais estável
    async capturarDescritor(video) {
        const opcoes = new faceapi.TinyFaceDetectorOptions({ inputSize: 320, scoreThreshold: 0.5 });
        const leituras = [];

        for (let tentativa = 0; tentativa < 20 && leituras.length < 3; tentativa++) {
            const resultado = await faceapi
                .detectSingleFace(video, opcoes)
                .withFaceLandmarks()
                .withFaceDescriptor();
            if (resultado) leituras.push(Array.from(resultado.descriptor));
            await new Promise(r => setTimeout(r, 250));
        }

        if (!leituras.length) {
            throw new Error("Não encontramos um rosto. Olhe para a câmera, em um lugar iluminado, e tente de novo.");
        }

        return leituras[0].map((_, i) => leituras.reduce((soma, l) => soma + l[i], 0) / leituras.length);
    },

    // Abre uma janela com a câmera e devolve o descritor (ou null se a pessoa cancelar)
    capturarComJanela(titulo, instrucao) {
        const janela = document.createElement("dialog");
        janela.className = "dialogo-camera";
        janela.setAttribute("aria-labelledby", "camera-titulo");
        janela.innerHTML = `
            <h2 id="camera-titulo">${escaparHtml(titulo)}<span class="ponto">.</span></h2>
            <p class="texto-secundario">${escaparHtml(instrucao)}</p>
            <div class="camera">
                <video playsinline muted aria-label="Imagem da sua câmera"></video>
                <div class="camera-moldura" aria-hidden="true"></div>
            </div>
            <p class="camera-status" role="status" aria-live="polite">Preparando a câmera...</p>
            <div class="linha-botoes">
                <button type="button" class="botao botao-secundario" data-cancelar>Cancelar</button>
                <button type="button" class="botao" data-capturar disabled>Capturar</button>
            </div>`;
        document.body.appendChild(janela);

        const video = janela.querySelector("video");
        const status = janela.querySelector(".camera-status");
        const botaoCapturar = janela.querySelector("[data-capturar]");
        let stream = null;
        let terminou = false;

        return new Promise(resolve => {
            const encerrar = descritor => {
                if (terminou) return;
                terminou = true;
                this.fecharCamera(stream);
                janela.close();
                janela.remove();
                resolve(descritor);
            };

            janela.querySelector("[data-cancelar]").addEventListener("click", () => encerrar(null));
            janela.addEventListener("cancel", e => { e.preventDefault(); encerrar(null); });

            botaoCapturar.addEventListener("click", async () => {
                botaoCapturar.disabled = true;
                status.textContent = "Analisando o seu rosto...";
                try {
                    encerrar(await this.capturarDescritor(video));
                } catch (erro) {
                    status.textContent = erro.message;
                    botaoCapturar.disabled = false;
                }
            });

            janela.showModal();

            (async () => {
                try {
                    await this.carregarModelos();
                    stream = await this.abrirCamera(video);
                    if (terminou) return this.fecharCamera(stream);
                    status.textContent = "Posicione o rosto dentro do contorno e toque em Capturar.";
                    botaoCapturar.disabled = false;
                    botaoCapturar.focus();
                } catch (erro) {
                    status.textContent = erro.name === "NotAllowedError"
                        ? "Você não permitiu o uso da câmera. Libere a câmera nas configurações do navegador."
                        : (erro.message || "Não foi possível abrir a câmera.");
                }
            })();
        });
    }
};
