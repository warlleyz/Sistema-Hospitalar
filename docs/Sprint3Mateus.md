# Sprint 3 — cadastros, filtros e indicadores

Abra as telas de [pacientes](http://localhost:8080/app/pacientes.html),
[profissionais](http://localhost:8080/app/profissionais.html) e
[indicadores](http://localhost:8080/app/indicadores.html) com o backend em execução.

## Cadastros e filtros

- Consulte, cadastre e edite pacientes e profissionais por suas telas ou pelos
  recursos `/pacientes` e `/profissionais`.
- Na lista de profissionais, combine especialidade e início previsto. Por exemplo,
  `/profissionais?especialidade=Cardiologia&inicio=2026-12-08T10:00:00`.
- Na tela de atendimentos, combine paciente, profissional e situação. Exemplo de API
  em `/consultas?pacienteId=1&profissionalId=2&situacao=CONCLUIDA`.
- Emergências são ordenadas de crítica a baixa, com desempate por horário e ID.
  O serviço usa critérios funcionais para combinar filtros e ordenação.

## Indicadores

Consulte `/indicadores?inicio=2026-12-01T00:00:00&fim=2027-01-01T00:00:00`.
As consultas concluídas são contadas pela data efetiva de término, com início
inclusivo e fim exclusivo em horário local. Um período vazio ou invertido retorna 409.

Totais por modalidade e profissional incluem todos os registros de atendimento,
inclusive agendados e cancelados. Esses dois indicadores abrangem todo o histórico.
Modalidades sem registros aparecem com zero. As internações são consultadas separadamente.

Quartos disponíveis têm vagas e quartos ocupados têm pacientes. Um quarto parcialmente
ocupado conta em ambos os indicadores.
