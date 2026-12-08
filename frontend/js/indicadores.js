import { api } from "./api.js";

const periodo = document.querySelector("#periodo");
const status = document.querySelector("#status");
const botao = periodo.querySelector("button");
const dataLocal = d => [d.getFullYear(), String(d.getMonth() + 1).padStart(2, "0"), "01"].join("-") + "T00:00";
const hoje = new Date();
periodo.elements.inicio.value = dataLocal(hoje);
periodo.elements.fim.value = dataLocal(new Date(hoje.getFullYear(), hoje.getMonth() + 1, 1));

function preencherLista(id, entradas, vazio) {
    const lista = document.querySelector("#" + id);
    lista.replaceChildren();
    for (const [chave, valor] of entradas) {
        const item = document.createElement("li");
        item.textContent = chave + ": " + valor;
        lista.append(item);
    }
    if (!entradas.length && vazio) {
        const item = document.createElement("li");
        item.textContent = vazio;
        lista.append(item);
    }
}
async function consultar() {
    if (botao.disabled) return;
    for (const id of ["consultas", "disponiveis", "ocupados"]) document.querySelector("#" + id).textContent = "—";
    preencherLista("modalidades", []);
    preencherLista("profissionais", []);
    if (periodo.elements.inicio.value >= periodo.elements.fim.value) {
        status.textContent = "O início deve ser anterior ao fim.";
        return;
    }
    botao.disabled = true;
    status.textContent = "Carregando...";
    try {
        const dados = await api("/indicadores?" + new URLSearchParams(new FormData(periodo)));
        document.querySelector("#consultas").textContent = dados.consultasRealizadas;
        document.querySelector("#disponiveis").textContent = dados.quartosDisponiveis;
        document.querySelector("#ocupados").textContent = dados.quartosOcupados;
        preencherLista("modalidades", Object.entries(dados.atendimentosPorModalidade));
        preencherLista("profissionais", Object.entries(dados.atendimentosPorProfissional)
            .map(([id, quantidade]) => ["Profissional #" + id, quantidade]), "Nenhum atendimento registrado.");
        status.textContent = "Indicadores atualizados.";
    } catch (erro) {
        status.textContent = erro.message;
    } finally { botao.disabled = false; }
}
periodo.addEventListener("submit", evento => { evento.preventDefault(); consultar(); });
consultar();
