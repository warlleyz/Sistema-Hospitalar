package br.edu.pucminas.hospital.indicadores;

import br.edu.pucminas.hospital.atendimentos.model.*;
import br.edu.pucminas.hospital.atendimentos.repository.AtendimentoRepository;
import br.edu.pucminas.hospital.compartilhado.erros.RegraNegocioException;
import br.edu.pucminas.hospital.quartos.dto.QuartoResposta;
import br.edu.pucminas.hospital.quartos.service.QuartoService;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IndicadoresService {
    public record Indicadores(long consultasRealizadas, Map<String, Long> atendimentosPorModalidade,
        long quartosDisponiveis, long quartosOcupados, Map<Long, Long> atendimentosPorProfissional) { }

    private final AtendimentoRepository atendimentos;
    private final QuartoService quartos;

    public IndicadoresService(AtendimentoRepository atendimentos, QuartoService quartos) {
        this.atendimentos = atendimentos;
        this.quartos = quartos;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Indicadores consultar(LocalDateTime inicio, LocalDateTime fim) {
        if (inicio == null || fim == null || !inicio.isBefore(fim))
            throw new RegraNegocioException("O inicio deve ser anterior ao fim do periodo.");
        List<Atendimento> registros = atendimentos.findAllByOrderByInicioPrevistoAscIdAsc();
        List<QuartoResposta> ocupacao = quartos.listar();
        Predicate<Atendimento> consultaConcluida = a -> a instanceof Consulta
            && a.getSituacao() == SituacaoAtendimento.CONCLUIDA;
        Predicate<Atendimento> noPeriodo = a -> a.getFimEfetivo() != null
            && !a.getFimEfetivo().isBefore(inicio) && a.getFimEfetivo().isBefore(fim);
        long realizadas = registros.stream().filter(consultaConcluida.and(noPeriodo)).count();
        Map<String, Long> modalidades = new TreeMap<>();
        List.of("ROTINA", "ESPECIALIZADA", "EMERGENCIA", "CIRURGIA")
            .forEach(m -> modalidades.put(m, 0L));
        modalidades.putAll(agrupar(registros, Atendimento::modalidade));
        long disponiveis = ocupacao.stream().filter(q -> q.vagasDisponiveis() > 0).count();
        long ocupados = ocupacao.stream().filter(q -> q.ocupacaoAtual() > 0).count();
        return new Indicadores(realizadas, modalidades, disponiveis, ocupados,
            agrupar(registros, Atendimento::getProfissionalId));
    }

    private static <K extends Comparable<? super K>> Map<K, Long> agrupar(
        List<Atendimento> registros, Function<Atendimento, K> chave) {
        return registros.stream().collect(Collectors.groupingBy(chave, TreeMap::new, Collectors.counting()));
    }
}
