# Sistema Hospitalar — Sprint 3

Projeto de Programação Modular da PUC Minas. A aplicação reúne atendimentos,
quartos, internações, histórico e indicadores em uma interface web conectada à API.

## Executar

Requer JDK 25. A partir de `backend/`, execute:

| Ambiente | Verificar e gerar o JAR | Iniciar a aplicação |
| --- | --- | --- |
| PowerShell | `.\mvnw.cmd clean verify` | `.\mvnw.cmd spring-boot:run` |
| Linux, macOS ou Git Bash | `./mvnw clean verify` | `./mvnw spring-boot:run` |

Abra [o painel do hospital](http://localhost:8080/app/index.html). O JAR gerado
em `backend/target/hospital-0.0.1-SNAPSHOT.jar` também inclui as telas. Para
executá-lo, permaneça em `backend/` e use
`java -jar target/hospital-0.0.1-SNAPSHOT.jar`.

O H2 cria o banco em `backend/data/hospital.mv.db`. O Flyway aplica as migrações
ao iniciar. Faça uma cópia do banco existente antes de atualizar e consulte o
[guia de quartos e internações](docs/EntregaSprint3.md) se houver internações ativas
duplicadas. O banco inicia sem cadastros de demonstração.

## Demonstrar a entrega

1. Cadastre pacientes e profissionais. Crie um quarto e confira a lista de vagas.
2. Consulte o horário do profissional em Atendimentos, agende uma consulta e verifique que o horário
   ficou indisponível. Tente agendar o mesmo paciente no mesmo horário com outro profissional.
3. Registre duas emergências com prioridades diferentes e filtre os atendimentos.
4. Agende uma cirurgia com sala e fim previsto. Tente reservar a mesma sala em um intervalo
   sobreposto para outro paciente e cirurgião. Cancele a primeira e repita.
5. Registre uma internação, tente repetir a entrada do mesmo paciente em outro quarto,
   dê alta e confira que a vaga foi liberada e o histórico preservado.
6. Conclua uma consulta, abra Indicadores e selecione um período que inclua a conclusão.
   Confira os totais por modalidade e profissional e a ocupação dos quartos.

## Contratos da Sprint 3

| Recurso | Uso |
| --- | --- |
| `/consultas`, `/emergencias`, `/cirurgias` | Atendimentos com filtros combináveis por paciente, profissional e situação. Emergências são ordenadas por prioridade. |
| `/quartos?comVagas=true` | Quartos com vaga, incluindo quartos parcialmente ocupados. |
| `/internacoes` | Entrada, edição, consulta e alta. O banco garante uma internação ativa por paciente. |
| `/pacientes/{id}/historico` | Histórico consolidado de atendimentos e internações. |
| `/indicadores?inicio=…&fim=…` | Consultas concluídas no período, atendimentos por modalidade e profissional e ocupação dos quartos. |

A migração V303 adiciona sala e fim previsto às cirurgias. A V304 garante a
unicidade da internação ativa. A documentação detalha o
[agendamento](docs/AgendaSprint3.md), os [filtros e indicadores](docs/Sprint3Mateus.md)
e as [internações](docs/EntregaSprint3.md).

A [conferência do enunciado](docs/ConformidadeTrabalhoPratico.md) relaciona os
campos, as operações e as sete regras de negócio aos módulos e testes. Também
explica a escolha do H2 relacional em arquivo.

## Equipe

- Warlley Silva Baião Braga — agenda, cirurgias, histórico e integração.
- Mateus Andrade Motta — cadastros, critérios de consulta e indicadores.
- Luiz Gustavo Moura e Souza — quartos, internações, altas e ocupação.
