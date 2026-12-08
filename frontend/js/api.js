"use strict";

async function solicitarApi(caminho, opcoes = {}) {
    const resposta = await fetch(caminho, {
        ...opcoes,
        headers: { Accept: "application/json", ...(opcoes.body ? {"Content-Type": "application/json"} : {}) }
    });
    const dados = await resposta.json().catch(() => null);
    if (!resposta.ok) {
        const campos = Array.isArray(dados?.campos)
            ? dados.campos.map(c => c.campo + ": " + c.mensagem) : [];
        throw new Error([dados?.mensagem || "Erro HTTP " + resposta.status, ...campos].join(" | "));
    }
    if (dados === null) throw new Error("A API não retornou dados JSON.");
    return dados;
}
