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
