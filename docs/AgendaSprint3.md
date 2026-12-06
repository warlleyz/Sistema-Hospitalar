# Agenda e histórico da Sprint 3

Suba a aplicação do diretório `backend/` com JDK 25 e `./mvnw spring-boot:run`
ou `.\mvnw.cmd spring-boot:run` no PowerShell. Abra
[Atendimentos](http://localhost:8080/app/consultas.html) ou
[Histórico](http://localhost:8080/app/historico.html). O Maven inclui a pasta
`frontend/` no JAR em `/app/`, na mesma origem da API. Os formulários usam
os IDs dos cadastros de pacientes e profissionais retornados pela API.

## Reserva e confirmação

- Consultas e emergências continuam com um horário previsto ou de entrada.
  Cirurgias novas exigem também `salaCirurgica` e `fimPrevisto` no
  `POST /cirurgias`. Use o mesmo código para a mesma sala. O backend
  remove espaços nas extremidades e converte o código para maiúsculas.
- O período cirúrgico inclui o início e exclui o fim. Outro procedimento
  pode começar na mesma sala no instante em que a reserva anterior termina.
  O paciente e o profissional também ficam reservados durante esse período.
  Um atendimento sem duração prevista ocupa o instante informado.
- O cancelamento e o não comparecimento liberam a reserva. A conclusão
  mantém o horário reservado no histórico. Enquanto um atendimento estiver
  em andamento, o paciente não pode iniciar outro. Uma sala em uso também
  impede iniciar outra cirurgia naquela sala, mesmo após o fim previsto.
- Uma consulta especializada exige a especialidade solicitada e a categoria
  especialista. Uma cirurgia exige a categoria cirurgião. O tipo cirúrgico
  é texto descritivo e o projeto não usa uma tabela de habilitações por procedimento.
- Conflito de reserva ou atendimento em andamento retorna HTTP 409 com
  `ATENDIMENTO_INDISPONIVEL`. Incompatibilidade profissional retorna HTTP 409
  com `PROFISSIONAL_INCOMPATIVEL`.
- A migração V303 preserva cirurgias anteriores. Sem sala e fim previsto
  registrados, elas continuam disponíveis no histórico e ocupam o horário
  original do paciente e do profissional.

## Conferência pelo navegador

Com pacientes e profissionais cadastrados, registre um atendimento para
um paciente e tente repetir o horário com outro profissional. Cadastre
uma cirurgia e tente reservar a mesma sala para outro paciente e
cirurgião em um período sobreposto. Cancele a primeira cirurgia e repita
a reserva. Inicie e conclua um atendimento, registre observações e
consulte o histórico do paciente.
