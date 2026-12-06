# Sistema Hospitalar

Trabalho prático de Programação Modular, Engenharia de Software, PUC Minas.

## Sprint 2 — entrega integrada

API REST com pacientes, profissionais da saúde, consultas de rotina e especializadas,
emergências, cirurgias, quartos, internações, altas e histórico médico consolidado.
As três frentes estão reunidas na `main`, preservando os commits dos integrantes.

## Executar e testar

Requer **JDK 25**. O Maven Wrapper baixa Maven e dependências no primeiro uso;
não é necessário instalar Maven nem um servidor de banco separado.

No **Git Bash**, a partir da raiz:

```bash
cd backend
./mvnw clean verify
./mvnw spring-boot:run
```

No **PowerShell**, a partir da raiz:

```powershell
cd backend
.\mvnw.cmd clean verify
.\mvnw.cmd spring-boot:run
```

O build da Sprint 3 foi validado com **67 testes, sem falhas, erros ou testes ignorados** e gera
`backend/target/hospital-0.0.1-SNAPSHOT.jar`. Para executar o JAR a partir de `backend/`:

```bash
java -jar target/hospital-0.0.1-SNAPSHOT.jar
```

API em `http://localhost:8080`. Encerre com `Ctrl+C`. O banco relacional H2 é
persistido em `backend/data/hospital.mv.db`, ignorado no Git. Os testes usam bancos
separados e não apagam dados da aplicação. O caminho do banco é relativo: inicie
sempre de `backend/`. Não há dados demonstrativos previamente cadastrados.

## Recursos

| Recurso | Finalidade |
| --- | --- |
| `/pacientes` | Cadastro, listagem, consulta e atualização |
| `/profissionais` | Cadastro, categorias e filtros por especialidade/horário |
| `/consultas` | Rotina, especializadas, estados e registros clínicos |
| `/emergencias` | Prioridade e evolução do atendimento |
| `/cirurgias` | Agendamento, execução e informações pré/pós-operatórias |
| `/quartos` | Capacidade, tipos, ocupação e vagas |
| `/internacoes` | Entrada, atualização, alta e histórico por paciente |
| `/pacientes/{id}/historico` | Histórico médico consolidado |
| `/atendimentos/disponibilidade` | Disponibilidade de profissional por início previsto |

Cadastre primeiro pacientes e profissionais para registrar atendimentos e
internações. Os IDs utilizados devem ser os retornados pela API. As regras e
decisões de implementação estão na entrega consolidada.

## Documentação de entrega

- [Entrega consolidada, decisões e critérios](docs/EntregaSprint2.md).
- [Quartos e internações: Sprint 3, contratos e demonstração](docs/EntregaSprint3.md).
- [Diagrama de classes atualizado](docs/diagrama-classes.md).

## Integrantes e contribuições

| Integrante | Desenvolvimento | Contribuição |
| --- | --- | --- |
| Warlley Silva Baião Braga | `main` | Fundação, atendimentos, agenda, histórico consolidado e integração final |
| Mateus Andrade Motta | branch `mateus` | Pacientes, profissionais, categorias e busca por disponibilidade |
| Luiz Gustavo Moura e Souza | branch `luiz` | Quartos, internações, ocupação, alta e respectivos testes |

## Sprint 1 e limites do escopo

As telas de [quartos](http://localhost:8080/quartos.html) e
[internações](http://localhost:8080/internacoes.html) estão integradas à API na Sprint 3.
São incluídas no JAR pelo Maven; abra esses endereços após iniciar a aplicação.
Os cadastros de pacientes e profissionais devem existir na API para registrar entradas.
As demais telas continuam como protótipos da Sprint 1, sob responsabilidade das outras frentes.
A entrega consolidada explicita as decisões técnicas onde os PDFs não detalham as regras.

Preservados: [diagrama original](docs/sprint-1/diagrama-classes.svg),
[Mermaid original](docs/sprint-1/diagrama-classes.md), [cartões CRC](docs/sprint-1/cartoes-crc.docx).
