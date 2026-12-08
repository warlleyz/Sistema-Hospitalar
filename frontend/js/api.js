export async function api(path, method = 'GET', data) {
    const response = await fetch(path, {
        method,
        headers: data ? { 'Content-Type': 'application/json' } : undefined,
        body: data ? JSON.stringify(data) : undefined
    });
    const payload = await response.json().catch(() => null);
    if (!response.ok) {
        const details = payload?.campos?.map(({ campo, mensagem }) => campo + ': ' + mensagem) ?? [];
        throw new Error([payload?.mensagem ?? ('Erro HTTP ' + response.status), ...details].join(' '));
    }
    return payload;
}

export function options(select, records, label = 'Selecione') {
    select.replaceChildren(new Option(label, ''), ...records.map(record => new Option(record.nome, record.id)));
}

export function row(table, values) {
    const entry = table.insertRow();
    for (const value of values) {
        const cell = entry.insertCell();
        if (value instanceof Node) cell.append(value);
        else cell.textContent = value ?? '—';
    }
}

export function names(records) {
    return new Map(records.map(record => [record.id, record.nome]));
}

export function displayDate(value) {
    if (!value) return '—';
    const [date, time] = value.split('T');
    return date.split('-').reverse().join('/') + (time ? ' ' + time.slice(0, 5) : '');
}

export { api as requisicao };

export function mensagem(texto, erro = false) {
    const aviso = document.querySelector("#mensagem");
    aviso.textContent = texto;
    aviso.setAttribute("role", erro ? "alert" : "status");
    aviso.style.color = erro ? "#a32121" : "#17562b";
}

export function celula(linha, valor) {
    const td = document.createElement("td");
    td.textContent = valor ?? "—";
    linha.append(td);
    return td;
}

export function botao(texto, acao) {
    const elemento = document.createElement("button");
    elemento.type = "button";
    elemento.textContent = texto;
    elemento.addEventListener("click", acao);
    return elemento;
}

export async function executar(formulario, acao) {
    const controles = [...formulario.querySelectorAll("button")];
    controles.forEach(controle => controle.disabled = true);
    try { await acao(); }
    catch (erro) { mensagem(erro.message, true); }
    finally { controles.forEach(controle => controle.disabled = false); }
}
