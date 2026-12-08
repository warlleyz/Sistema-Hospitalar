"use strict";

const form = document.querySelector("#cadastro");
const recurso = form.dataset.recurso;
const prof = recurso === "profissionais";
const singular = prof ? "profissional" : "paciente";
const lista = document.querySelector("#registros");
const filtros = document.querySelector("#filtros");
const statusForm = document.querySelector("#form-status");
const statusLista = document.querySelector("#lista-status");
const salvar = document.querySelector("#salvar");
const cancelar = document.querySelector("#cancelar");
const campos = [...document.querySelectorAll("th[data-campo]")].map(th => th.dataset.campo);
let editando = null;
let versaoLista = 0;

function categoria() {
    if (!prof) return;
    const area = form.elements.areaCirurgica;
    const habilitada = form.elements.categoria.value === "CIRURGIAO";
    area.disabled = !habilitada;
    area.required = habilitada;
    if (!habilitada) area.value = "";
}
function limpar() {
    editando = null;
    form.reset();
    categoria();
    document.querySelector("#form-title").textContent = "Novo " + singular;
    salvar.textContent = "Cadastrar";
    cancelar.hidden = true;
}
function editar(registro) {
    editando = registro.id;
    for (const campo of form.elements) {
        if (campo.name) campo.value = registro[campo.name] ?? "";
    }
    categoria();
    statusForm.textContent = "";
    document.querySelector("#form-title").textContent = "Editar " + singular + " #" + editando;
    salvar.textContent = "Salvar alterações";
    cancelar.hidden = false;
    form.elements.nome.focus();
}
async function carregar() {
    const versao = ++versaoLista;
    const parametros = new URLSearchParams();
    if (filtros) for (const [chave, valor] of new FormData(filtros)) {
        if (valor.trim()) parametros.set(chave, valor.trim());
    }
    statusLista.textContent = "Carregando...";
    lista.replaceChildren();
    try {
        const registros = await solicitarApi("/" + recurso + (parametros.size ? "?" + parametros : ""));
        if (versao !== versaoLista) return;
        for (const registro of registros) {
            const linha = lista.insertRow();
            for (const campo of campos) linha.insertCell().textContent = registro[campo] ?? "";
            const botao = document.createElement("button");
            botao.type = "button";
            botao.textContent = "Editar";
            botao.setAttribute("aria-label", "Editar " + registro.nome);
            botao.addEventListener("click", () => { if (!salvar.disabled) editar(registro); });
            linha.insertCell().append(botao);
        }
        statusLista.textContent = registros.length ? registros.length + " registro(s)." : "Nenhum registro encontrado.";
    } catch (erro) {
        if (versao === versaoLista) statusLista.textContent = erro.message;
    }
}
form.addEventListener("submit", async evento => {
    evento.preventDefault();
    if (salvar.disabled) return;
    const id = editando;
    const dados = Object.fromEntries(new FormData(form));
    if (prof) dados.areaCirurgica = dados.areaCirurgica || null;
    salvar.disabled = cancelar.disabled = true;
    try {
        await solicitarApi("/" + recurso + (id === null ? "" : "/" + id), {
            method: id === null ? "POST" : "PUT", body: JSON.stringify(dados)
        });
        limpar();
        statusForm.textContent = id === null ? "Cadastro realizado." : "Alterações salvas.";
        await carregar();
    } catch (erro) {
        statusForm.textContent = erro.message;
    } finally {
        salvar.disabled = cancelar.disabled = false;
    }
});
cancelar.addEventListener("click", () => { limpar(); statusForm.textContent = ""; });
document.querySelector("#atualizar").addEventListener("click", carregar);
if (prof) {
    form.elements.categoria.addEventListener("change", categoria);
    filtros.addEventListener("submit", evento => { evento.preventDefault(); carregar(); });
    filtros.addEventListener("reset", () => queueMicrotask(carregar));
}
limpar();
carregar();
