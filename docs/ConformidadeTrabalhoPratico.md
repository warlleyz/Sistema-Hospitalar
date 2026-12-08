# Conferência do Trabalho Prático

Referência da disciplina de Programação Modular da PUC Minas. A página 1 do
enunciado descreve a arquitetura e a persistência. A página 2 define o escopo,
as sete regras de negócio e os campos mínimos das entidades.

## Arquitetura e persistência

O backend organiza o domínio por módulos. Controllers expõem a API REST com
Spring Boot, services coordenam regras e transações, repositories acessam o banco
e o model representa entidades, estados e transições. Em atendimentos, a classe
abstrata `Atendimento` reúne o comportamento comum. Consulta de rotina, consulta
especializada, emergência e cirurgia implementam as regras de cada modalidade.
Módulos consultam cadastros por contratos Java e expõem DTOs na API.

O projeto usa **H2 relacional em arquivo**. A modelagem tabular atende aos
vínculos entre quartos, internações e atendimentos. Restrições de unicidade,
transações e bloqueios protegem as operações concorrentes, e o Flyway versiona o
esquema. O modo em arquivo preserva os dados entre execuções e dispensa instalar
um servidor de banco para a avaliação. O backend atende as telas e a API na mesma
origem.

Erros de entrada, recurso inexistente e conflito retornam, respectivamente,
HTTP 400, 404 e 409. O tratador REST devolve códigos e mensagens para casos como
horário ocupado, profissional incompatível, quarto sem vagas e internação ativa
duplicada.

## Campos e operações

| Requisito do enunciado | Onde conferir |
| --- | --- |
| Paciente com nome, CPF, nascimento, telefone, endereço e e-mail | Tela Pacientes e `/pacientes`. Cadastro, consulta, listagem e atualização. `PacienteApiTest` e `PersistenciaCadastrosTest`. |
| Profissional com nome, registro, especialidade, telefone e e-mail | Tela Profissionais e `/profissionais`. Cadastro, consulta, atualização e filtros. `ProfissionalApiTest` e `IntegracaoCadastrosAgendaTest`. |
| Consulta vinculada a paciente e profissional, com data, horário, motivo e observações | Tela Atendimentos e `/consultas`. Observações médicas podem ser registradas após o início. `AtendimentoApiTest` e `AtendimentoTest`. |
| Internação com paciente, profissional, quarto, entrada, alta prevista, alta efetiva e observações | Tela Internações e `/internacoes`. A alta atualiza a ocupação e preserva o registro. `InternacaoApiTest` e `PersistenciaInternacoesTest`. |
| Quarto com identificação, andar, capacidade máxima e situação | Tela Quartos e `/quartos`. A situação e as vagas são calculadas a partir da ocupação ativa. `QuartoApiTest`. |
| Histórico com consultas, internações e registros clínicos | Tela Histórico e `/pacientes/{id}/historico`. Situações e datas distinguem atendimentos realizados dos agendados e altas previstas das efetivas. `EntregaSprint2Test`. |
| Disponibilidade de atendimento e consulta de informações administrativas | A tela Atendimentos consulta a disponibilidade do profissional para o início informado. A tela Indicadores consulta `/indicadores`. `AtendimentoApiTest` e `IndicadoresServiceTest`. |

## Regras de negócio

| Regra | Como o projeto aplica |
| --- | --- |
| 1. O paciente pode ter diversas consultas e internações ao longo do tempo | O histórico preserva registros anteriores. A regra de internação única vale durante a internação ativa. |
| 2. Toda consulta tem paciente e profissional responsável | O serviço verifica os dois cadastros antes de persistir a consulta. |
| 3. O profissional tem no máximo um atendimento no mesmo horário | A agenda verifica a reserva dentro da transação. Cirurgias reservam o intervalo previsto. |
| 4. Toda internação tem paciente e quarto disponível | O serviço valida o paciente e verifica a vaga com o quarto bloqueado. |
| 5. A ocupação do quarto respeita a capacidade | Entrada, alta e alteração de capacidade sincronizam no mesmo quarto. `ConcorrenciaInternacoesTest` cobre a disputa pela última vaga. |
| 6. O histórico mantém consultas e internações | O serviço consulta os registros persistidos por paciente e retorna os detalhes clínicos. |
| 7. As operações respeitam disponibilidade e integridade | Validação de entrada, transações e restrições do banco protegem as gravações. A suíte cobre concorrência, persistência e atualização do esquema. |

Para repetir a verificação com JDK 25, siga o comando `clean verify` e o roteiro
de demonstração do [README](../README.md).
