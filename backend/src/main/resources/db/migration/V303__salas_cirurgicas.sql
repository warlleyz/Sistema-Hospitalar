ALTER TABLE atendimento ADD sala_cirurgica VARCHAR(60);
ALTER TABLE atendimento ADD fim_previsto TIMESTAMP(9);
ALTER TABLE atendimento ADD CONSTRAINT ck_atendimento_reserva_cirurgica CHECK (
    (sala_cirurgica IS NULL AND fim_previsto IS NULL) OR
    (modalidade = 'CIRURGIA' AND sala_cirurgica IS NOT NULL AND fim_previsto IS NOT NULL AND fim_previsto > inicio_previsto)
);
CREATE INDEX idx_atendimento_sala_inicio ON atendimento(sala_cirurgica, inicio_previsto);
CREATE INDEX idx_atendimento_paciente_situacao ON atendimento(paciente_id, situacao);
