import { api, options, row, names, displayDate } from './api.js';

const form = document.querySelector('#paciente-form');
const select = form.elements.paciente;
const button = form.querySelector('button');
const status = document.querySelector('#resultado');
const panel = document.querySelector('#historico');
const attendance = document.querySelector('#atendimentos tbody');
const admissions = document.querySelector('#internacoes tbody');

let professionals = new Map();
let rooms = new Map();

form.addEventListener('submit', async event => {
    event.preventDefault();
    panel.hidden = true;
    button.disabled = true;
    status.textContent = 'Consultando histórico…';
    try {
        const history = await api('/pacientes/' + encodeURIComponent(select.value) + '/historico');
        panel.querySelector('h3').textContent = 'Histórico de ' + history.paciente.nome;
        attendance.replaceChildren();
        admissions.replaceChildren();
        for (const item of history.atendimentos) {
            const notes = [item.motivo, item.observacoes, item.especialidade, item.encaminhamento, item.prioridade,
                item.salaCirurgica, item.observacoesPreOperatorias, item.observacoesPosOperatorias].filter(Boolean).join(' · ');
            row(attendance, [item.modalidade, displayDate(item.inicioPrevisto), professionals.get(item.profissionalId) ??
                item.profissionalId, item.situacao, notes]);
        }
        for (const item of history.internacoes) {
            row(admissions, [displayDate(item.dataEntrada), displayDate(item.dataAltaEfetiva),
                rooms.get(item.quartoId) ?? item.quartoId, professionals.get(item.profissionalId) ?? item.profissionalId,
                item.situacao, item.observacoes]);
        }
        if (!attendance.rows.length) row(attendance, ['Nenhum atendimento.']);
        if (!admissions.rows.length) row(admissions, ['Nenhuma internação.']);
        status.textContent = '';
        panel.hidden = false;
    } catch (error) {
        status.textContent = error.message;
    } finally {
        button.disabled = false;
    }
});

try {
    const [patients, staff, roomRecords] = await Promise.all([api('/pacientes'), api('/profissionais'), api('/quartos')]);
    options(select, patients);
    professionals = names(staff);
    rooms = names(roomRecords.map(room => ({ id: room.id, nome: room.numero })));
    button.disabled = !patients.length;
    if (!patients.length) status.textContent = 'Nenhum paciente cadastrado.';
} catch (error) {
    status.textContent = error.message;
}
