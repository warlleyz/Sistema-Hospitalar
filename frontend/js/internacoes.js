import { requisicao, mensagem, celula, botao, executar } from "./api.js";

const form = document.querySelector("#form-internacao");
const altaForm = document.querySelector("#form-alta");
const paciente = form.elements.pacienteId;
const profissional = form.elements.profissionalId;
const quarto = form.elements.quartoId;
let registros = [], pacientes = [], profissionais = [], quartos = [], editando = null, altaId = null;

function opcoes(select, dados, rotulo) {
    const anterior = select.value;
    select.replaceChildren(new Option("Selecione", ""));
    dados.forEach(item => select.add(new Option(rotulo(item), String(item.id))));
    select.value = anterior;
}

function novo() {
    editando = null;
    form.reset();
    paciente.disabled = quarto.disabled = form.elements.dataEntrada.disabled = false;
    document.querySelector("#titulo-form").textContent = "Nova internação";
    document.querySelector("#salvar").textContent = "Registrar";
}

function nome(dados, id) { return dados.find(item => item.id === id)?.nome || "#" + id; }
function data(valor) { return valor ? valor.split("-").reverse().join("/") : "—"; }

function renderizar() {
    const corpo = document.querySelector("tbody");
    corpo.replaceChildren();
    const situacao = document.querySelector("#situacao").value;
    const pacienteId = document.querySelector("#historico-paciente").value;
    for (const registro of registros.filter(item => (!situacao || item.situacao === situacao)
        && (!pacienteId || item.pacienteId === Number(pacienteId)))) {
        const linha = document.createElement("tr");
        const local = quartos.find(item => item.id === registro.quartoId);
        [registro.id, nome(pacientes, registro.pacienteId), nome(profissionais, registro.profissionalId),
            local ? local.numero + " (#" + local.id + ")" : "#" + registro.quartoId,
            data(registro.dataEntrada), data(registro.dataPrevistaAlta), data(registro.dataAltaEfetiva),
            registro.situacao, registro.observacoes].forEach(valor => celula(linha, valor));
        const acoes = celula(linha, "");
        if (registro.situacao === "ATIVA") {
            acoes.append(botao("Editar", () => {
                novo();
                editando = registro.id;
                paciente.value = registro.pacienteId;
                quarto.value = registro.quartoId;
                profissional.value = registro.profissionalId;
                form.elements.dataEntrada.value = registro.dataEntrada;
                form.elements.dataPrevistaAlta.value = registro.dataPrevistaAlta || "";
                form.elements.observacoes.value = registro.observacoes || "";
                paciente.disabled = quarto.disabled = form.elements.dataEntrada.disabled = true;
                document.querySelector("#titulo-form").textContent = "Editar internação #" + registro.id;
                document.querySelector("#salvar").textContent = "Salvar";
                profissional.focus();
            }), botao("Dar alta", () => {
                altaId = registro.id;
                altaForm.reset();
                altaForm.hidden = false;
                document.querySelector("#titulo-alta").textContent = "Alta da internação #" + registro.id;
                altaForm.elements.dataAltaEfetiva.min = registro.dataEntrada;
                altaForm.elements.dataAltaEfetiva.focus();
            }));
        }
        corpo.append(linha);
    }
    if (!corpo.children.length) celula(corpo.appendChild(document.createElement("tr")), "Nenhuma internação encontrada.").colSpan = 10;
}

async function carregar() {
    const dados = await Promise.all(["/internacoes", "/pacientes", "/profissionais", "/quartos"].map(url => requisicao(url)));
    [registros, pacientes, profissionais, quartos] = dados;
    opcoes(paciente, pacientes, item => item.nome + " (#" + item.id + ")");
    opcoes(profissional, profissionais, item => item.nome + " (#" + item.id + ")");
    opcoes(quarto, quartos, item => item.numero + " — " + item.ocupacaoAtual + "/" + item.capacidadeMaxima + " ocupados; " + item.vagasDisponiveis + " vaga(s)");
    opcoes(document.querySelector("#historico-paciente"), pacientes, item => item.nome + " (#" + item.id + ")");
    document.querySelector("#ocupacao").textContent = quartos.map(item =>
        "Quarto " + item.numero + ": " + item.ocupacaoAtual + "/" + item.capacidadeMaxima + " ocupados, " + item.vagasDisponiveis + " vaga(s)").join(" | ") || "Nenhum quarto cadastrado.";
    renderizar();
}

async function recarregarAposSucesso(texto) {
    mensagem(texto);
    try { await carregar(); }
    catch (erro) { mensagem(texto + " Não foi possível atualizar os dados: " + erro.message, true); }
}

form.addEventListener("submit", evento => {
    evento.preventDefault();
    executar(form, async () => {
        const dados = {
            profissionalId: Number(profissional.value),
            dataPrevistaAlta: form.elements.dataPrevistaAlta.value || null,
            observacoes: form.elements.observacoes.value
        };
        if (editando === null) Object.assign(dados, {
            pacienteId: Number(paciente.value), quartoId: Number(quarto.value),
            dataEntrada: form.elements.dataEntrada.value
        });
        try {
            await requisicao(editando === null ? "/internacoes" : "/internacoes/" + editando,
                editando === null ? "POST" : "PUT", dados);
        } catch (erro) {
            try { await carregar(); } catch { /* Mantem a mensagem da operacao recusada. */ }
            throw erro;
        }
        novo();
        await recarregarAposSucesso("Internação salva.");
    });
});
altaForm.addEventListener("submit", evento => {
    evento.preventDefault();
    executar(altaForm, async () => {
        await requisicao("/internacoes/" + altaId + "/alta", "PATCH", { dataAltaEfetiva: altaForm.elements.dataAltaEfetiva.value });
        altaForm.hidden = true;
        if (editando === altaId) novo();
        altaId = null;
        await recarregarAposSucesso("Alta registrada. Vaga liberada.");
    });
});
document.querySelector("#cancelar").addEventListener("click", novo);
document.querySelector("#cancelar-alta").addEventListener("click", () => { altaForm.hidden = true; altaId = null; });
document.querySelector("#atualizar").addEventListener("click", () => executar(form, carregar));
document.querySelector("#situacao").addEventListener("change", renderizar);
document.querySelector("#historico-paciente").addEventListener("change", renderizar);
window.addEventListener("focus", () => executar(form, carregar));
executar(form, carregar);
