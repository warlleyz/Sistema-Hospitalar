package br.edu.pucminas.hospital.indicadores;

import br.edu.pucminas.hospital.atendimentos.model.*;
import br.edu.pucminas.hospital.atendimentos.repository.AtendimentoRepository;
import br.edu.pucminas.hospital.compartilhado.erros.RegraNegocioException;
import br.edu.pucminas.hospital.quartos.dto.QuartoResposta;
import br.edu.pucminas.hospital.quartos.model.*;
import br.edu.pucminas.hospital.quartos.service.QuartoService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class IndicadoresServiceTest {
    private final AtendimentoRepository repository = mock(AtendimentoRepository.class);
    private final QuartoService quartos = mock(QuartoService.class);
    private final IndicadoresService service = new IndicadoresService(repository, quartos);
    private final LocalDateTime inicio = LocalDateTime.of(2026, 12, 1, 0, 0);
    private final LocalDateTime fim = inicio.plusDays(1);

    private ConsultaRotina concluida(LocalDateTime termino, long profissional) {
        var consulta = new ConsultaRotina(1L, profissional, inicio.minusDays(2), "Teste");
        consulta.alterarSituacao(SituacaoAtendimento.EM_ATENDIMENTO, termino.minusMinutes(20));
        consulta.alterarSituacao(SituacaoAtendimento.CONCLUIDA, termino);
        return consulta;
    }

    @Test void contaPeloFimEfetivoComInicioInclusivoEFimExclusivo() {
        var agendada = new ConsultaRotina(1L, 2L, inicio, "Teste");
        when(repository.findAllByOrderByInicioPrevistoAscIdAsc()).thenReturn(List.of(
            concluida(inicio.minusNanos(1), 2L), concluida(inicio, 2L),
            concluida(fim.minusNanos(1), 3L), concluida(fim, 3L), agendada,
            new Emergencia(1L, 2L, inicio, "Teste", Prioridade.CRITICA)));
        when(quartos.listar()).thenReturn(List.of());
        var resultado = service.consultar(inicio, fim);
        assertEquals(2L, resultado.consultasRealizadas());
        assertEquals(5L, resultado.atendimentosPorModalidade().get("ROTINA").longValue());
        assertEquals(1L, resultado.atendimentosPorModalidade().get("EMERGENCIA").longValue());
        assertEquals(Map.of(2L, 4L, 3L, 2L), resultado.atendimentosPorProfissional());
    }

    @Test void consultaSemDadosRetornaZerosEMapaVazio() {
        when(repository.findAllByOrderByInicioPrevistoAscIdAsc()).thenReturn(List.of());
        when(quartos.listar()).thenReturn(List.of());
        var r = service.consultar(inicio, fim);
        assertEquals(0, r.consultasRealizadas());
        assertEquals(Map.of("ROTINA", 0L, "ESPECIALIZADA", 0L, "EMERGENCIA", 0L, "CIRURGIA", 0L),
            r.atendimentosPorModalidade());
        assertEquals(0, r.quartosDisponiveis());
        assertEquals(0, r.quartosOcupados());
        assertTrue(r.atendimentosPorProfissional().isEmpty());
    }

    @Test void quartoParcialContaNosDoisIndicadores() {
        when(repository.findAllByOrderByInicioPrevistoAscIdAsc()).thenReturn(List.of());
        when(quartos.listar()).thenReturn(List.of(
            new QuartoResposta(1L, "101", 1, 2, SituacaoQuarto.OCUPADO, 1, 1, TipoQuarto.COLETIVO),
            new QuartoResposta(2L, "102", 1, 1, SituacaoQuarto.DISPONIVEL, 0, 1, TipoQuarto.INDIVIDUAL),
            new QuartoResposta(3L, "103", 1, 1, SituacaoQuarto.OCUPADO, 1, 0, TipoQuarto.INDIVIDUAL)));
        var r = service.consultar(inicio, fim);
        assertEquals(2, r.quartosDisponiveis());
        assertEquals(2, r.quartosOcupados());
    }

    @Test void rejeitaPeriodoVazioOuInvertido() {
        assertThrows(RegraNegocioException.class, () -> service.consultar(inicio, inicio));
        assertThrows(RegraNegocioException.class, () -> service.consultar(fim, inicio));
        verifyNoInteractions(repository, quartos);
    }
}
