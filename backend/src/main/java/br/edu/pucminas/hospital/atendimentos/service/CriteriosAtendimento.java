package br.edu.pucminas.hospital.atendimentos.service;

import br.edu.pucminas.hospital.atendimentos.model.*;
import java.util.Comparator;
import java.util.Objects;
import java.util.function.Predicate;

/** Criterios reutilizaveis, sem alterar agenda ou transicoes. */
public final class CriteriosAtendimento {
    private CriteriosAtendimento() { }

    public static Predicate<Atendimento> filtros(Long pacienteId, Long profissionalId, SituacaoAtendimento situacao) {
        Predicate<Atendimento> paciente = a -> pacienteId == null || Objects.equals(pacienteId, a.getPacienteId());
        Predicate<Atendimento> profissional = a -> profissionalId == null || Objects.equals(profissionalId, a.getProfissionalId());
        Predicate<Atendimento> estado = a -> situacao == null || situacao == a.getSituacao();
        return paciente.and(profissional).and(estado);
    }

    public static Comparator<Atendimento> ordemCronologica() {
        return Comparator.comparing(Atendimento::getInicioPrevisto).thenComparing(Atendimento::getId);
    }

    public static Comparator<Atendimento> ordemEmergencias() {
        return Comparator.<Atendimento>comparingInt(a -> switch (((Emergencia) a).getPrioridade()) {
            case CRITICA -> 0;
            case ALTA -> 1;
            case MODERADA -> 2;
            case BAIXA -> 3;
        }).thenComparing(ordemCronologica());
    }
}
