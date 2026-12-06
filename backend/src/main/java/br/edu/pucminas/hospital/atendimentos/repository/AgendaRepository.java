package br.edu.pucminas.hospital.atendimentos.repository;

import java.time.LocalDateTime;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** O bloqueio no banco serializa escritas da agenda inclusive entre instancias. */
@Repository
public class AgendaRepository {
    private final JdbcTemplate jdbc;
    public AgendaRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    public void bloquear() {
        jdbc.queryForObject("SELECT id FROM controle_agenda WHERE id = 1 FOR UPDATE", Long.class);
    }
    public boolean ocupado(Long profissional, LocalDateTime inicio) {
        return profissionalOcupado(profissional, inicio, inicio);
    }
    public boolean profissionalOcupado(Long profissional, LocalDateTime inicio, LocalDateTime fim) {
        return jdbc.queryForObject("""
            SELECT COUNT(*) FROM reserva_agenda r JOIN atendimento a ON a.id = r.atendimento_id
            WHERE r.profissional_id = ?
              AND (r.inicio_previsto = ? OR (r.inicio_previsto < ? AND COALESCE(a.fim_previsto, r.inicio_previsto) > ?))
            """, Long.class, profissional, inicio, fim, inicio) > 0;
    }
    public void reservar(Long atendimento, Long profissional, LocalDateTime inicio) {
        jdbc.update("INSERT INTO reserva_agenda(atendimento_id, profissional_id, inicio_previsto) VALUES (?, ?, ?)",
            atendimento, profissional, inicio);
    }
    public boolean pacienteOcupado(Long paciente, LocalDateTime inicio, LocalDateTime fim) {
        return jdbc.queryForObject("""
            SELECT COUNT(*) FROM reserva_agenda r JOIN atendimento a ON a.id = r.atendimento_id
            WHERE a.paciente_id = ?
              AND (r.inicio_previsto = ? OR (r.inicio_previsto < ? AND COALESCE(a.fim_previsto, r.inicio_previsto) > ?))
            """, Long.class, paciente, inicio, fim, inicio) > 0;
    }
    public boolean salaOcupada(String sala, LocalDateTime inicio, LocalDateTime fim) {
        return jdbc.queryForObject("""
            SELECT COUNT(*) FROM reserva_agenda r JOIN atendimento a ON a.id = r.atendimento_id
            WHERE a.sala_cirurgica = ? AND r.inicio_previsto < ? AND a.fim_previsto > ?
            """, Long.class, sala, fim, inicio) > 0;
    }
    public boolean salaEmUso(String sala, Long atendimento) {
        return jdbc.queryForObject("""
            SELECT COUNT(*) FROM atendimento WHERE sala_cirurgica = ? AND id <> ? AND situacao = 'EM_ATENDIMENTO'
            """, Long.class, sala, atendimento) > 0;
    }
    public boolean pacienteEmAtendimento(Long paciente) {
        return jdbc.queryForObject("""
            SELECT COUNT(*) FROM atendimento WHERE paciente_id = ? AND situacao = 'EM_ATENDIMENTO'
            """, Long.class, paciente) > 0;
    }
    public void liberar(Long atendimento) {
        jdbc.update("DELETE FROM reserva_agenda WHERE atendimento_id = ?", atendimento);
    }
}
