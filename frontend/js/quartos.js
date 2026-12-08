import { requisicao, mensagem, celula, botao, executar } from "./api.js";

const form = document.querySelector("#form-quarto");
const filtro = document.querySelector("#com-vagas");
let editando = null;

function novo() {
    editando = null;
    form.reset();
    document.querySelector("#titulo-form").textContent = "Novo quarto";
    document.querySelector("#salvar").textContent = "Cadastrar";
}

async function carregar() {
    const quartos = await requisicao("/quartos?comVagas=" + filtro.checked);
    const corpo = document.querySelector("tbody");
    corpo.replaceChildren();
    for (const quarto of quartos) {
        const linha = document.createElement("tr");
        [quarto.id, quarto.numero, quarto.andar, quarto.tipo, quarto.capacidadeMaxima,
            quarto.ocupacaoAtual, quarto.vagasDisponiveis, quarto.situacao].forEach(valor => celula(linha, valor));
        celula(linha, "").append(botao("Editar", () => {
            editando = quarto.id;
            form.elements.numero.value = quarto.numero;
            form.elements.andar.value = quarto.andar;
            form.elements.capacidadeMaxima.value = quarto.capacidadeMaxima;
            document.querySelector("#titulo-form").textContent = "Editar quarto #" + quarto.id;
            document.querySelector("#salvar").textContent = "Salvar";
            form.elements.numero.focus();
        }));
        corpo.append(linha);
    }
    if (!quartos.length) celula(corpo.appendChild(document.createElement("tr")), "Nenhum quarto encontrado.").colSpan = 9;
}

form.addEventListener("submit", evento => {
    evento.preventDefault();
    executar(form, async () => {
        const dados = {
            numero: form.elements.numero.value.trim(),
            andar: Number(form.elements.andar.value),
            capacidadeMaxima: Number(form.elements.capacidadeMaxima.value)
        };
        await requisicao(editando === null ? "/quartos" : "/quartos/" + editando,
            editando === null ? "POST" : "PUT", dados);
        novo();
        mensagem("Quarto salvo.");
        try { await carregar(); }
        catch (erro) { mensagem("Quarto salvo. Não foi possível atualizar a lista: " + erro.message, true); }
    });
});
document.querySelector("#cancelar").addEventListener("click", novo);
filtro.addEventListener("change", () => executar(form, carregar));
document.querySelector("#atualizar").addEventListener("click", () => executar(form, carregar));
window.addEventListener("focus", () => executar(form, carregar));
executar(form, carregar);
