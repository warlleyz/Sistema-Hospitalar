package br.edu.pucminas.hospital.atendimentos;

import br.edu.pucminas.hospital.atendimentos.model.*;
import br.edu.pucminas.hospital.atendimentos.service.CriteriosAtendimento;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CriteriosAtendimentoTest {
    private final LocalDateTime horario = LocalDateTime.of(2026, 12, 1, 10, 0);

    @Test void combinaPacienteProfissionalESituacao() {
        var certa = new ConsultaRotina(1L, 2L, horario, "Teste");
        var outroPaciente = new ConsultaRotina(3L, 2L, horario, "Teste");
        var outroProfissional = new ConsultaRotina(1L, 4L, horario, "Teste");
        var cancelada = new ConsultaRotina(1L, 2L, horario, "Teste");
        cancelada.alterarSituacao(SituacaoAtendimento.CANCELADA, null);
        var registros = List.of(certa, outroPaciente, outroProfissional, cancelada);
        assertEquals(List.of(certa), registros.stream()
            .filter(CriteriosAtendimento.filtros(1L, 2L, SituacaoAtendimento.AGENDADA)).toList());
        assertEquals(registros, registros.stream().filter(CriteriosAtendimento.filtros(null, null, null)).toList());
    }

    private Emergencia emergencia(long id, Prioridade prioridade, LocalDateTime inicio) {
        var e = mock(Emergencia.class);
        when(e.getId()).thenReturn(id);
        when(e.getPrioridade()).thenReturn(prioridade);
        when(e.getInicioPrevisto()).thenReturn(inicio);
        return e;
    }

    @Test void ordenaPorPrioridadeHorarioEId() {
        var baixa = emergencia(1L, Prioridade.BAIXA, horario.minusDays(1));
        var moderada = emergencia(2L, Prioridade.MODERADA, horario);
        var alta = emergencia(3L, Prioridade.ALTA, horario);
        var criticaTardia = emergencia(4L, Prioridade.CRITICA, horario.plusHours(1));
        var criticaIdMaior = emergencia(6L, Prioridade.CRITICA, horario);
        var criticaIdMenor = emergencia(5L, Prioridade.CRITICA, horario);
        assertEquals(List.of(criticaIdMenor, criticaIdMaior, criticaTardia, alta, moderada, baixa),
            List.of(baixa, criticaIdMaior, alta, criticaTardia, moderada, criticaIdMenor)
                .stream().sorted(CriteriosAtendimento.ordemEmergencias()).toList());
    }
}
