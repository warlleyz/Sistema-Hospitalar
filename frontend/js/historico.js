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

select.addEventListener('change', () => {
    panel.hidden = true;
    status.textContent = '';
});

form.addEventListener('submit', async event => {
    event.preventDefault();
    panel.hidden = true;
    button.disabled = true;
    const patientId = select.value;
    select.disabled = true;
    status.textContent = 'Consultando histórico…';
    try {
        const history = await api('/pacientes/' + encodeURIComponent(patientId) + '/historico');
        panel.querySelector('h3').textContent = 'Histórico de ' + history.paciente.nome;
        attendance.replaceChildren();
        admissions.replaceChildren();
        for (const item of history.atendimentos) {
            const notes = [
                ['Motivo', item.motivo],
                ['Observações', item.observacoes],
                ['Especialidade', item.especialidade],
                ['Encaminhamento', item.encaminhamento],
                ['Prioridade', item.prioridade],
                ['Tipo de cirurgia', item.tipoCirurgia],
                ['Sala', item.salaCirurgica],
                ['Pré-operatório', item.observacoesPreOperatorias],
                ['Pós-operatório', item.observacoesPosOperatorias]
            ].filter(([, value]) => value).map(([label, value]) => label + ': ' + value).join(' · ');
            row(attendance, [item.modalidade, displayDate(item.inicioPrevisto), displayDate(item.inicioEfetivo),
                displayDate(item.fimEfetivo), professionals.get(item.profissionalId) ?? item.profissionalId,
                item.situacao, notes]);
        }
        for (const item of history.internacoes) {
            row(admissions, [displayDate(item.dataEntrada), displayDate(item.dataPrevistaAlta), displayDate(item.dataAltaEfetiva),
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
        select.disabled = false;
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
