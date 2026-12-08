# Sprint 3 — frente Mateus (entrega parcial para revisão)

## Execução
A partir de backend/, com JDK 25: `.\mvnw.cmd clean verify` e `.\mvnw.cmd spring-boot:run`.
Abrir http://localhost:8080/ui/pacientes.html, /ui/profissionais.html ou /ui/indicadores.html.
As telas usam a mesma origem e os arquivos do diretório frontend; manter a árvore do repositório disponível.

## Indicadores
GET /indicadores?inicio=2026-12-01T00:00:00&fim=2027-01-01T00:00:00
Somente consultas CONCLUIDA, considerando fimEfetivo no intervalo [inicio, fim), horário local.
Período vazio ou invertido é rejeitado (409). Modalidade e profissional contam todos os registros
de atendimento (inclusive agendados/cancelados), independentemente do período; internações são
um recurso separado. Modalidades sem dados aparecem com zero; profissionais sem registros não
aparecem. Quartos disponíveis têm vagasDisponiveis > 0; ocupados têm ocupacaoAtual > 0.
Um quarto parcialmente ocupado conta em ambos. Confirmar esse contrato com Luiz antes do merge.

## Cadastros
GET/POST /pacientes; PUT /pacientes/{id}. GET/POST /profissionais; PUT /profissionais/{id}.
GET /profissionais?especialidade=Cardiologia&inicio=2026-12-08T10:00:00
Os formulários exibem mensagem e campos da resposta de erro do backend.

## Atendimento — integração ainda pendente de alinhamento com Warlley
CriteriosAtendimento contém Predicate composto e Comparator para prioridade/horário/ID.
Proposta: acrescentar @RequestParam(required = false) @Positive Long profissionalId na listagem
do AtendimentoController; chamar sobrecarga listar(recurso, pacienteId, profissionalId, situacao).
Manter assinatura antiga delegando com profissionalId null, para preservar clientes e testes.
Na sobrecarga de AtendimentoService, validar o profissional quando presente e reaproveitar a busca
por paciente. Após filtrar pertence(a, recurso), aplicar CriteriosAtendimento.filtros(paciente,
profissionalId, situacao); ordenar emergências com ordemEmergencias(), demais com
ordemCronologica(), e mapear AtendimentoResposta::de. Não mudar historicoDoPaciente, agenda,
cirurgias ou transições. Requisição proposta (ainda não implementada):
GET /consultas?pacienteId=1&profissionalId=2&situacao=CONCLUIDA
GET /emergencias deve ficar ordenado CRITICA, ALTA, MODERADA, BAIXA, horário e ID crescentes.

## Verificação
Foram escritos testes JUnit de composição de filtros, desempate, limites, vazio e sobreposição
de ocupação. Ainda não executados: o ambiente de edição não tem JDK 25 nem acesso ao Git via terminal.
Após alinhamento, incluir teste de integração HTTP dos filtros e executar o build completo.
Roteiro manual: cadastrar/editar paciente e profissional; atualizar a página e confirmar persistência;
testar erro de CPF duplicado; filtrar profissional por especialidade e horário; consultar indicadores
sem registros e após concluir consulta; confirmar que quarto parcialmente ocupado conta em ambos.
