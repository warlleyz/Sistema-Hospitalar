package br.edu.pucminas.hospital.atendimentos.service;

import br.edu.pucminas.hospital.atendimentos.dto.*;
import br.edu.pucminas.hospital.atendimentos.dto.Pedidos.*;
import br.edu.pucminas.hospital.atendimentos.model.*;
import br.edu.pucminas.hospital.atendimentos.repository.*;
import br.edu.pucminas.hospital.compartilhado.contratos.Cadastros;
import br.edu.pucminas.hospital.compartilhado.contratos.ConsultaDisponibilidade;
import br.edu.pucminas.hospital.compartilhado.erros.*;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AtendimentoService implements ConsultaDisponibilidade {
    private final AtendimentoRepository repository;
    private final AgendaRepository agenda;
    private final Cadastros cadastros;
    public AtendimentoService(AtendimentoRepository repository, AgendaRepository agenda, Cadastros cadastros) {
        this.repository = repository; this.agenda = agenda; this.cadastros = cadastros;
    }
    public AtendimentoResposta criarConsulta(NovaConsulta p) {
        if (p.tipo() == null) throw new RegraNegocioException("Tipo de consulta obrigatorio.");
        if (p.tipo() == TipoConsulta.ROTINA && p.especialidade() != null)
            throw new RegraNegocioException("Especialidade solicitada pertence a consulta especializada.");
        Atendimento a = p.tipo() == TipoConsulta.ROTINA
            ? new ConsultaRotina(p.pacienteId(), p.profissionalId(), p.inicioPrevisto(), p.motivo())
            : new ConsultaEspecializada(p.pacienteId(), p.profissionalId(), p.inicioPrevisto(), p.motivo(), p.especialidade());
        return criar(a);
    }
    public AtendimentoResposta criarEmergencia(NovaEmergencia p) {
        return criar(new Emergencia(p.pacienteId(), p.profissionalId(), p.entrada(), p.motivo(), p.prioridade()));
    }
    public AtendimentoResposta criarCirurgia(NovaCirurgia p) {
        return criar(new Cirurgia(p.pacienteId(), p.profissionalId(), p.inicioPrevisto(), p.descricao(),
            p.tipoCirurgia(), p.observacoesPreOperatorias(), p.salaCirurgica(), p.fimPrevisto()));
    }
    private AtendimentoResposta criar(Atendimento a) {
        agenda.bloquear();
        cadastros.paciente(a.getPacienteId());
        a.validarProfissional(cadastros.profissional(a.getProfissionalId()));
        var inicio = a.getInicioPrevisto();
        var fim = a instanceof Cirurgia c ? c.getFimPrevisto() : inicio;
        if (agenda.profissionalOcupado(a.getProfissionalId(), inicio, fim))
            throw new AtendimentoIndisponivelException("Profissional ja possui atendimento neste horario.");
        if (agenda.pacienteOcupado(a.getPacienteId(), inicio, fim))
            throw new AtendimentoIndisponivelException("Paciente ja possui atendimento neste horario.");
        if (a instanceof Cirurgia c && agenda.salaOcupada(c.getSalaCirurgica(), inicio, fim))
            throw new AtendimentoIndisponivelException("Sala cirurgica ja reservada neste periodo.");
        repository.saveAndFlush(a);
        agenda.reservar(a.getId(), a.getProfissionalId(), a.getInicioPrevisto());
        return AtendimentoResposta.de(a);
    }
    @Transactional(readOnly = true)
    public List<AtendimentoResposta> listar(String recurso, Long paciente, Long profissional, SituacaoAtendimento situacao) {
        if (paciente != null) cadastros.paciente(paciente);
        if (profissional != null) cadastros.profissional(profissional);
        var registros = paciente == null ? repository.findAllByOrderByInicioPrevistoAscIdAsc()
            : repository.findByPacienteIdOrderByInicioPrevistoAscIdAsc(paciente);
        var ordem = "emergencias".equals(recurso) ? CriteriosAtendimento.ordemEmergencias() : CriteriosAtendimento.ordemCronologica();
        return registros.stream().filter(a -> pertence(a, recurso))
            .filter(CriteriosAtendimento.filtros(paciente, profissional, situacao))
            .sorted(ordem).map(AtendimentoResposta::de).toList();
    }
    @Transactional(readOnly = true)
    public AtendimentoResposta consultar(String recurso, Long id) { return AtendimentoResposta.de(obter(recurso, id)); }
    @Transactional(readOnly = true)
    public List<AtendimentoResposta> historicoDoPaciente(Long pacienteId) {
        cadastros.paciente(pacienteId);
        return repository.findByPacienteIdOrderByInicioPrevistoAscIdAsc(pacienteId).stream()
            .map(AtendimentoResposta::de).toList();
    }
    public AtendimentoResposta transicionar(String recurso, Long id, Transicao p) {
        agenda.bloquear();
        var a = obter(recurso, id);
        if (p.situacao() == SituacaoAtendimento.EM_ATENDIMENTO) {
            cadastros.paciente(a.getPacienteId());
            a.validarProfissional(cadastros.profissional(a.getProfissionalId()));
            if (a.getSituacao() != SituacaoAtendimento.EM_ATENDIMENTO && agenda.pacienteEmAtendimento(a.getPacienteId()))
                throw new AtendimentoIndisponivelException("Paciente ja esta em atendimento.");
            if (a instanceof Cirurgia c && c.getSalaCirurgica() != null && agenda.salaEmUso(c.getSalaCirurgica(), id))
                throw new AtendimentoIndisponivelException("Sala cirurgica em uso.");
        }
        a.alterarSituacao(p.situacao(), p.momento());
        if (!a.reservaHorario()) agenda.liberar(id);
        repository.flush();
        return AtendimentoResposta.de(a);
    }
    public AtendimentoResposta registrar(String recurso, Long id, RegistroClinico p) {
        agenda.bloquear();
        var a = obter(recurso, id);
        a.registrarObservacoes(p.observacoes());
        if (p.encaminhamento() != null) {
            if (!(a instanceof ConsultaRotina r)) throw new RegraNegocioException("Encaminhamento exige consulta de rotina.");
            r.encaminhar(p.encaminhamento());
        }
        if (p.observacoesPosOperatorias() != null) {
            if (!(a instanceof Cirurgia c)) throw new RegraNegocioException("Pos-operatorio exige cirurgia.");
            c.registrarPosOperatorio(p.observacoesPosOperatorias());
        }
        repository.flush();
        return AtendimentoResposta.de(a);
    }
    @Transactional(readOnly = true)
    public boolean disponivel(Long profissional, LocalDateTime inicio) {
        cadastros.profissional(profissional);
        return !agenda.ocupado(profissional, inicio);
    }
    private Atendimento obter(String recurso, Long id) {
        return repository.findById(id).filter(a -> pertence(a, recurso))
            .orElseThrow(() -> new RecursoNaoEncontradoException("Atendimento nao encontrado neste recurso."));
    }
    private boolean pertence(Atendimento a, String recurso) {
        return switch (recurso) {
            case "consultas" -> a instanceof Consulta;
            case "emergencias" -> a instanceof Emergencia;
            case "cirurgias" -> a instanceof Cirurgia;
            default -> false;
        };
    }
}
