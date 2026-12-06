export async function requisicao(caminho, metodo = "GET", dados) {
    if (location.protocol === "file:") {
        throw new Error("Abra esta tela pelo endereço da aplicação, em http://localhost:8080.");
    }
    let resposta;
    try {
        resposta = await fetch(caminho, {
            method: metodo,
            headers: dados === undefined ? {} : { "Content-Type": "application/json" },
            body: dados === undefined ? undefined : JSON.stringify(dados)
        });
    } catch {
        throw new Error("Não foi possível comunicar com o servidor. Tente atualizar os dados.");
    }
    let conteudo;
    try { conteudo = await resposta.json(); }
    catch { throw new Error("O servidor retornou uma resposta inválida. Atualize os dados."); }
    if (!resposta.ok) {
        const mensagens = {
            QUARTO_SEM_VAGAS: "O quarto está lotado. Escolha outro quarto com vagas.",
            PACIENTE_JA_INTERNADO: "Este paciente já possui uma internação ativa."
        };
        const campos = (conteudo.campos || []).map(campo => campo.campo + ": " + campo.mensagem);
        throw new Error(mensagens[conteudo.codigo] || [conteudo.mensagem, ...campos].filter(Boolean).join(" ") || "Não foi possível concluir a operação.");
    }
    return conteudo;
}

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
