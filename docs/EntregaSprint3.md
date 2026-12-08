# Sprint 3 — quartos e internações

Responsável: Luiz Gustavo Moura e Souza, branch `luiz`.

## Regras e concorrência

O bloqueio pessimista da linha do quarto continua compartilhado por entrada, alta
e alteração de capacidade. A contagem de internações ativas acontece após o bloqueio;
uma redução de capacidade abaixo da ocupação é recusada.

A migração nova `V304__paciente_internacao_ativa.sql` acrescenta a coluna calculada
`paciente_ativo_id`: paciente da internação enquanto não há alta, e NULL após a alta.
A restrição `uk_internacao_paciente_ativo` permite apenas uma internação ativa por
paciente, inclusive em quartos diferentes e entre processos distintos da aplicação.
A consulta prévia oferece uma mensagem antecipada; a restrição única é a garantia
sob concorrência. A violação específica é convertida em `PacienteJaInternadoException`.

Cada operação bloqueia um único quarto e depois grava a internação. Não há
transferência de quarto neste contrato; paciente, quarto e entrada são imutáveis.
Não foram acrescentados bloqueios de múltiplos quartos ou alterações no módulo de
pacientes. Alta e edição leem a internação após bloquear seu quarto para evitar
usar uma versão carregada antes de uma alta concorrente.

A alta mantém o registro, datas, quarto, observações e profissional no histórico.
Na mesma transação, deixa de contar na ocupação e libera a chave de paciente ativo.
Uma previsão de alta, isoladamente, não libera vaga.

## Atualização de banco

As migrações anteriores permanecem intactas. A V304 não remove nem reescreve
internações e foi testada sobre banco da Sprint 2 com entradas ativas e encerradas.
O banco do projeto é H2; a expressão calculada e sua unicidade foram validadas nele.

Se um banco antigo já contiver duas internações ativas para o mesmo paciente, a
criação da restrição falhará em vez de apagar ou encerrar registros automaticamente.
Antes de atualizar tal banco, identificar as inconsistências com:

```sql
SELECT paciente_id, COUNT(*)
FROM internacao
WHERE data_alta_efetiva IS NULL
GROUP BY paciente_id
HAVING COUNT(*) > 1;
```

A correção desses registros exige decidir quais altas correspondem ao histórico real.

## Contrato para indicadores

`GET /quartos?comVagas=true` retorna somente quartos com `vagasDisponiveis > 0`,
incluindo os parcialmente ocupados. `false` ou parâmetro omitido retorna todos.
Utilize os literais `true` e `false`; valor inválido retorna HTTP 400.
A ordenação permanece por número e ID. A resposta é uma lista JSON.

```http
GET http://localhost:8080/quartos?comVagas=true
```

Formato de um quarto parcialmente ocupado (IDs e números dependem do cadastro):

```json
[
  {
    "id": 1,
    "numero": "VALIDA-A",
    "andar": 2,
    "capacidadeMaxima": 2,
    "situacao": "OCUPADO",
    "ocupacaoAtual": 1,
    "vagasDisponiveis": 1,
    "tipo": "COLETIVO"
  }
]
```

`ocupacaoAtual` conta internações sem alta efetiva;
`vagasDisponiveis = capacidadeMaxima - ocupacaoAtual`.
`situacao=OCUPADO` significa que existe ocupação, podendo ainda haver vagas.
Para indicadores, conte a lista filtrada para quartos com vagas; para quartos
com alguma ocupação, filtre `ocupacaoAtual > 0` na listagem completa.

`QuartoService.filtrar(Predicate<QuartoResposta>)` recebe critérios diferentes
sem duplicar métodos. O controller fornece uma lambda; a operação usa
`Stream.filter` e referência de método na conversão. O teste também fornece
um predicado por andar para verificar a reutilização.

## Operações usadas pelas telas

| Método e URL | Corpo ou finalidade |
| --- | --- |
| GET /quartos | Listagem completa; filtro opcional `comVagas` |
| POST /quartos | `numero`, `andar`, `capacidadeMaxima`, `tipo` opcional |
| PUT /quartos/{id} | Mesmos campos do cadastro; capacidade respeita ocupação |
| GET /pacientes | Pacientes reais para seleção |
| GET /profissionais | Profissionais reais para seleção |
| GET /internacoes | Ativas e encerradas; `pacienteId` opcional |
| GET /internacoes/paciente/{pacienteId} | Histórico de internações do paciente |
| POST /internacoes | `pacienteId`, `profissionalId`, `quartoId`, `dataEntrada`, `dataPrevistaAlta` e `observacoes` opcionais |
| PUT /internacoes/{id} | `profissionalId` obrigatório; `dataPrevistaAlta` e `observacoes` opcionais; apenas enquanto ativa |
| PATCH /internacoes/{id}/alta | `dataAltaEfetiva` obrigatória, igual ou posterior à entrada |

Datas usam `YYYY-MM-DD`. IDs são os retornados pela API. Campos desconhecidos
são recusados; registros encerrados não podem ser editados ou receber segunda alta.
O frontend não envia `tipo`; o backend o calcula conforme a capacidade, como já
permitido pelo contrato da Sprint 2.

## Erros

Os códigos abaixo são propostas para alinhar com Warley; não houve alinhamento.
O formato central `codigo`, `mensagem`, `campos` foi preservado.

| HTTP | Código | Situação |
| --- | --- | --- |
| 409 | QUARTO_SEM_VAGAS | `QuartoSemVagasException`: quarto cheio |
| 409 | PACIENTE_JA_INTERNADO | `PacienteJaInternadoException`: entrada ativa duplicada |
| 409 | REGRA_NEGOCIO | Datas inválidas, capacidade abaixo da ocupação e demais regras |
| 409 | CONFLITO_DADOS | Demais conflitos de integridade/concorrência |
| 400 | ENTRADA_INVALIDA | JSON, enum ou campos inválidos |
| 404 | NAO_ENCONTRADO | ID inexistente |

```json
{"codigo":"QUARTO_SEM_VAGAS","mensagem":"Quarto sem vagas disponiveis.","campos":[]}
```

## Execução e validação

Em `backend/`, JDK 25 e Maven Wrapper:

```powershell
.\mvnw.cmd -version
.\mvnw.cmd clean verify
java -jar target/hospital-0.0.1-SNAPSHOT.jar
```

Abrir `http://localhost:8080/app/quartos.html` e `http://localhost:8080/app/internacoes.html`.
O frontend é servido pelo próprio backend, com caminhos relativos para a API.
Não é necessário CORS ou servidor de frontend separado. Abrir o HTML pelo sistema
de arquivos não é o modo de execução suportado.

Validação em Windows, Maven 3.9.16, Temurin 25.0.5.1:
**67 testes executados e aprovados; 0 falhas, 0 erros e 0 ignorados**.
Inclui os testes existentes, migração de banco anterior, persistência entre
reinícios, HTTP 409 e classe da exceção de lotação, paciente duplicado, alta e
nova entrada com histórico, filtro e redução concorrente de capacidade.

A disputa pela última vaga e as duas entradas do mesmo paciente usam threads
com largada coordenada e transações independentes. O cenário em quartos
diferentes é repetido cinco vezes. Há ainda uma disputa diretamente no banco
com `TransactionTemplate` e barreira após ambas as consultas sem internação ativa,
provando a restrição mesmo quando as duas validações prévias passam. Sem
`Thread.sleep` e sem mocks para comprovar a garantia no banco.

No navegador Edge 158, com aplicação empacotada e banco H2 de validação separado,
foram aprovados cadastro/edição de quarto e internação, rejeição de capacidade
inferior à ocupação, paciente duplicado, lotação, filtro de vagas, alta, nova entrada,
histórico e recarga da página. Também foram verificados erro de comunicação,
layout em desktop e celular, tabela com rolagem horizontal e ausência de erros
JavaScript. Os registros de validação não são incluídos no JAR ou no repositório.
Após reiniciar o processo da aplicação, as respostas de quartos e histórico foram
comparadas com as anteriores, mantendo ocupação, datas e vínculos. Os filtros de
internações ativas e encerradas também foram verificados no navegador.

## Demonstração

1. Cadastrar pela API pelo menos três pacientes e um profissional; usar os IDs retornados.
2. Em Quartos, cadastrar um quarto de capacidade 2 e outro de capacidade 1.
3. Em Internações, registrar o primeiro paciente no quarto de capacidade 2: ocupação 1, vaga 1.
4. Tentar o mesmo paciente no outro quarto: mensagem específica de internação ativa, HTTP 409.
5. Registrar o segundo paciente no primeiro quarto: ocupação 2, vagas 0.
6. Tentar o terceiro paciente nesse quarto: mensagem de lotação e `QUARTO_SEM_VAGAS`, HTTP 409.
7. Em Quartos, marcar “Somente quartos com vagas”: o quarto cheio desaparece.
8. Dar alta ao primeiro paciente: ocupação 1, vaga 1; o quarto volta ao filtro.
9. Registrar nova entrada do primeiro paciente, agora no outro quarto.
10. Filtrar o histórico pelo paciente e recarregar: registro anterior encerrado,
    com quarto e datas preservados, e nova internação ativa.

## Limites da entrega

Somente quartos e internações foram integrados no frontend. As telas das outras
frentes permanecem sob seus responsáveis; os cadastros necessários podem ser feitos
pela API. Não há dados demonstrativos inseridos na aplicação final.
A listagem com predicado é calculada em memória e consulta a ocupação por quarto,
seguindo a arquitetura atual; não foi acrescentada paginação nesta frente.
