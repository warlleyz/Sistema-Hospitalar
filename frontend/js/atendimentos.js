import { api, options, row, names, displayDate } from './api.js';

const form = document.querySelector('#atendimento');
const fields = form.elements;
const result = document.querySelector('#resultado');
const rows = document.querySelector('#atendimentos tbody');
const editor = document.querySelector('#editar');
const edit = editor.elements;
const filters = document.querySelector('#filtros-atendimentos');
const filterStatus = document.querySelector('#filtros-status');
const checkSlot = document.querySelector('#verificar-horario');
const slotStatus = document.querySelector('#disponibilidade');
let listVersion = 0;
let slotVersion = 0;

const resources = {
    ROTINA: 'consultas',
    ESPECIALIZADA: 'consultas',
    EMERGENCIA: 'emergencias',
    CIRURGIA: 'cirurgias'
};
const consultation = ['EM_ATENDIMENTO', 'CANCELADA', 'NAO_COMPARECEU'];
const transitions = {
    ROTINA: { AGENDADA: ['CONFIRMADA', ...consultation], CONFIRMADA: consultation },
    ESPECIALIZADA: { AGENDADA: ['CONFIRMADA', ...consultation], CONFIRMADA: consultation },
    EMERGENCIA: { AGUARDANDO: ['EM_ATENDIMENTO', 'CANCELADA'] },
    CIRURGIA: { AGENDADA: ['EM_ATENDIMENTO', 'CANCELADA'] }
};
let patients = new Map();
let professionals = new Map();
let selected;

function showField(field, visible, required = false) {
    field.closest('label').hidden = !visible;
    field.disabled = !visible;
    field.required = visible && required;
}

function updateForm() {
    const type = fields.modalidade.value;
    showField(fields.especialidade, type === 'ESPECIALIZADA', true);
    showField(fields.prioridade, type === 'EMERGENCIA', true);
    for (const name of ['salaCirurgica', 'fimPrevisto', 'tipoCirurgia', 'observacoesPreOperatorias']) {
        showField(fields[name], type === 'CIRURGIA', name !== 'observacoesPreOperatorias');
    }
}

function updateEditor() {
    const record = edit.acao.value === 'registro';
    const hasTime = ['EM_ATENDIMENTO', 'CONCLUIDA'].includes(edit.acao.value);
    showField(edit.momento, hasTime, true);
    showField(edit.observacoes, record, true);
    showField(edit.encaminhamento, record && selected.modalidade === 'ROTINA');
    showField(edit.observacoesPosOperatorias, record && selected.modalidade === 'CIRURGIA' && selected.situacao === 'CONCLUIDA');
}

function editRecord(item, actions) {
    selected = item;
    editor.reset();
    edit.acao.replaceChildren(...actions.map(action => new Option(
        action === 'registro' ? 'Salvar registro clínico' : action.replaceAll('_', ' '), action
    )));
    edit.observacoes.value = item.observacoes ?? '';
    edit.encaminhamento.value = item.encaminhamento ?? '';
    edit.observacoesPosOperatorias.value = item.observacoesPosOperatorias ?? '';
    document.querySelector('#edicao h3').textContent = 'Editar atendimento ' + item.id;
    document.querySelector('#edicao').hidden = false;
    updateEditor();
    edit.acao.focus();
}

async function refresh() {
    const version = ++listVersion;
    const query = new URLSearchParams([...new FormData(filters)].filter(([, value]) => value));
    const suffix = query.size ? '?' + query : '';
    const lists = await Promise.all(['consultas', 'emergencias', 'cirurgias'].map(resource => api('/' + resource + suffix)));
    if (version !== listVersion) return;
    rows.replaceChildren();
    for (const item of lists.flat()) {
        const actions = item.situacao === 'EM_ATENDIMENTO' ? ['CONCLUIDA'] :
            [...(transitions[item.modalidade]?.[item.situacao] ?? [])];
        if (['EM_ATENDIMENTO', 'CONCLUIDA'].includes(item.situacao)) actions.push('registro');
        const button = document.createElement('button');
        button.type = 'button';
        button.textContent = 'Editar';
        button.setAttribute('aria-label', 'Editar atendimento ' + item.id);
        button.disabled = actions.length === 0;
        button.addEventListener('click', () => editRecord(item, actions));
        row(rows, [item.modalidade, patients.get(item.pacienteId) ?? item.pacienteId,
            professionals.get(item.profissionalId) ?? item.profissionalId, displayDate(item.inicioPrevisto),
            item.situacao, item.prioridade ?? item.salaCirurgica, button]);
    }
    if (!rows.rows.length) row(rows, ['Nenhum atendimento encontrado.']);
}

async function submit(button, action, message) {
    button.disabled = true;
    try {
        await action();
        result.textContent = message;
        await refresh();
    } catch (error) {
        result.textContent = error.message;
    } finally {
        button.disabled = false;
    }
}

function clearSlot() {
    ++slotVersion;
    slotStatus.textContent = '';
}

for (const field of [fields.modalidade, fields.profissionalId, fields.inicioPrevisto]) {
    field.addEventListener('input', clearSlot);
}

checkSlot.addEventListener('click', async () => {
    const profissionalId = fields.profissionalId.value;
    const inicio = fields.inicioPrevisto.value;
    if (!profissionalId || !inicio) {
        slotStatus.textContent = 'Selecione o profissional e o horário para consultar.';
        return;
    }
    const version = ++slotVersion;
    checkSlot.disabled = true;
    slotStatus.textContent = 'Consultando horário…';
    try {
        const query = new URLSearchParams({ profissionalId, inicio });
        const { disponivel } = await api('/atendimentos/disponibilidade?' + query);
        if (version === slotVersion) {
            slotStatus.textContent = disponivel
                ? 'Profissional disponível no início informado. A reserva é confirmada ao registrar.'
                : 'Profissional indisponível no início informado.';
        }
    } catch (error) {
        if (version === slotVersion) slotStatus.textContent = error.message;
    } finally {
        checkSlot.disabled = false;
    }
});

fields.modalidade.addEventListener('change', updateForm);
filters.addEventListener('submit', async event => {
    event.preventDefault();
    filterStatus.textContent = 'Carregando…';
    try {
        await refresh();
        filterStatus.textContent = '';
    } catch (error) {
        filterStatus.textContent = error.message;
    }
});
edit.acao.addEventListener('change', updateEditor);
form.addEventListener('submit', event => {
    event.preventDefault();
    const input = Object.fromEntries(new FormData(form));
    const { modalidade, inicioPrevisto, motivo, ...values } = input;
    const ids = { pacienteId: Number(values.pacienteId), profissionalId: Number(values.profissionalId) };
    let payload;
    if (modalidade === 'CIRURGIA') {
        payload = { ...ids, inicioPrevisto, descricao: motivo, tipoCirurgia: values.tipoCirurgia,
            salaCirurgica: values.salaCirurgica, fimPrevisto: values.fimPrevisto };
        if (values.observacoesPreOperatorias) payload.observacoesPreOperatorias = values.observacoesPreOperatorias;
    } else if (modalidade === 'EMERGENCIA') {
        payload = { ...ids, entrada: inicioPrevisto, motivo, prioridade: values.prioridade };
    } else {
        payload = { ...ids, tipo: modalidade, inicioPrevisto, motivo };
        if (values.especialidade) payload.especialidade = values.especialidade;
    }
    submit(event.submitter, async () => {
        await api('/' + resources[modalidade], 'POST', payload);
        form.reset();
        clearSlot();
        updateForm();
    }, 'Atendimento registrado.');
});

editor.addEventListener('submit', event => {
    event.preventDefault();
    const { acao, ...values } = Object.fromEntries(new FormData(editor));
    const record = acao === 'registro';
    const data = record ? Object.fromEntries(Object.entries(values).filter(([, value]) => value.trim())) :
        { situacao: acao, momento: values.momento || null };
    const path = '/' + resources[selected.modalidade] + '/' + selected.id + (record ? '/registro' : '/situacao');
    submit(event.submitter, async () => {
        await api(path, 'PATCH', data);
        document.querySelector('#edicao').hidden = true;
    }, 'Atendimento atualizado.');
});

updateForm();
try {
    const [patientRecords, professionalRecords] = await Promise.all([api('/pacientes'), api('/profissionais')]);
    patients = names(patientRecords);
    professionals = names(professionalRecords);
    options(fields.pacienteId, patientRecords);
    options(fields.profissionalId, professionalRecords);
    options(filters.elements.pacienteId, patientRecords, 'Todos');
    options(filters.elements.profissionalId, professionalRecords, 'Todos');
    const register = form.querySelector('button[type="submit"]');
    register.disabled = !patients.size || !professionals.size;
    if (register.disabled) result.textContent = 'Cadastre um paciente e um profissional para registrar atendimentos.';
    await refresh();
} catch (error) {
    result.textContent = error.message;
}
