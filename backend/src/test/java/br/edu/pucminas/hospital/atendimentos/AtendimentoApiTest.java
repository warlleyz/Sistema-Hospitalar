package br.edu.pucminas.hospital.atendimentos;

import br.edu.pucminas.hospital.atendimentos.dto.Pedidos.*;
import br.edu.pucminas.hospital.atendimentos.model.*;
import br.edu.pucminas.hospital.atendimentos.service.AtendimentoService;
import br.edu.pucminas.hospital.compartilhado.erros.RegraNegocioException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:api-test;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000",
    "spring.jackson.deserialization.fail-on-unknown-properties=true"})
@AutoConfigureMockMvc
@Import(CadastrosTestConfig.class)
class AtendimentoApiTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired JdbcTemplate jdbc;
    @Autowired AtendimentoService service;
    private final LocalDateTime inicio = LocalDateTime.of(2026, 11, 20, 10, 0);
    @BeforeEach void limpar() {
        jdbc.update("DELETE FROM reserva_agenda");
        jdbc.update("DELETE FROM atendimento");
    }
    private String rotina(long paciente, long profissional) {
        return "{\"tipo\":\"ROTINA\",\"pacienteId\":" + paciente + ",\"profissionalId\":" + profissional
            + ",\"inicioPrevisto\":\"2026-11-20T10:00:00\",\"motivo\":\"Avaliacao\"}";
    }
    private long criar(String recurso, String json) throws Exception {
        var result = mvc.perform(post("/" + recurso).contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isCreated()).andExpect(header().exists("Location")).andReturn();
        return mapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }
    private void transicao(String recurso, long id, String situacao, String momento) throws Exception {
        var json = "{\"situacao\":\"" + situacao + "\",\"momento\":" + (momento == null ? "null" : "\"" + momento + "\"") + "}";
        mvc.perform(patch("/" + recurso + "/" + id + "/situacao").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isOk());
    }
    @Test void consultaCompletaRegistraEncaminhamentoEPreservaHistorico() throws Exception {
        long id = criar("consultas", rotina(1, 10));
        mvc.perform(get("/consultas/" + id)).andExpect(jsonPath("$.situacao").value("AGENDADA"));
        transicao("consultas", id, "CONFIRMADA", null);
        transicao("consultas", id, "EM_ATENDIMENTO", "2026-11-20T10:03:00");
        mvc.perform(patch("/consultas/" + id + "/registro").contentType(MediaType.APPLICATION_JSON)
            .content("{\"observacoes\":\"Acompanhamento\",\"encaminhamento\":\"Cardiologia\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.encaminhamento").value("Cardiologia"));
        transicao("consultas", id, "CONCLUIDA", "2026-11-20T10:30:00");
        mvc.perform(get("/consultas?pacienteId=1&situacao=CONCLUIDA")).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/consultas?pacienteId=2")).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(patch("/consultas/" + id + "/situacao").contentType(MediaType.APPLICATION_JSON).content("{\"situacao\":\"AGENDADA\"}"))
            .andExpect(status().isConflict());
    }
    @Test void rejeitaVinculosInexistentes() throws Exception {
        mvc.perform(post("/consultas").contentType(MediaType.APPLICATION_JSON).content(rotina(99, 10)))
            .andExpect(status().isNotFound()).andExpect(jsonPath("$.codigo").value("NAO_ENCONTRADO"));
        mvc.perform(post("/consultas").contentType(MediaType.APPLICATION_JSON).content(rotina(1, 99)))
            .andExpect(status().isNotFound());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM atendimento", Long.class)).isZero();
    }
    @Test void conflitosEntreModalidadesECancelamentoAtomico() throws Exception {
        long id = criar("consultas", rotina(1, 10));
        String emergencia = "{\"pacienteId\":2,\"profissionalId\":10,\"entrada\":\"2026-11-20T10:00:00\",\"motivo\":\"Dor\",\"prioridade\":\"ALTA\"}";
        mvc.perform(post("/emergencias").contentType(MediaType.APPLICATION_JSON).content(emergencia)).andExpect(status().isConflict());
        transicao("consultas", id, "CANCELADA", null);
        criar("emergencias", emergencia);
        mvc.perform(patch("/consultas/" + id + "/situacao").contentType(MediaType.APPLICATION_JSON)
            .content("{\"situacao\":\"CONCLUIDA\",\"momento\":\"2026-11-20T11:00:00\"}"))
            .andExpect(status().isConflict());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM reserva_agenda", Long.class)).isEqualTo(1);
    }
    @Test void profissionaisDiferentesPodemUsarMesmoHorario() throws Exception {
        criar("consultas", rotina(1, 10));
        criar("consultas", rotina(2, 11));
        mvc.perform(get("/consultas?pacienteId=2&profissionalId=11&situacao=AGENDADA"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].profissionalId").value(11));
        mvc.perform(get("/consultas?pacienteId=2&profissionalId=10&situacao=AGENDADA"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/atendimentos/disponibilidade?profissionalId=10&inicio=2026-11-20T10:00:00"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.disponivel").value(false));
    }
    @Test void pacienteNaoPodeReservarMesmoHorarioComOutroProfissional() throws Exception {
        long id = criar("consultas", rotina(1, 10));
        mvc.perform(post("/consultas").contentType(MediaType.APPLICATION_JSON).content(rotina(1, 11)))
            .andExpect(status().isConflict()).andExpect(jsonPath("$.codigo").value("ATENDIMENTO_INDISPONIVEL"));
        transicao("consultas", id, "CANCELADA", null);
        criar("consultas", rotina(1, 11));
    }
    @Test void pacienteNaoPodeIniciarOutroAtendimentoAntesDaConclusao() throws Exception {
        long primeiro = criar("consultas", rotina(1, 10));
        long segundo = criar("consultas", rotina(1, 11).replace("T10:00:00", "T11:00:00"));
        transicao("consultas", primeiro, "EM_ATENDIMENTO", "2026-11-20T10:00:00");
        mvc.perform(patch("/consultas/" + segundo + "/situacao").contentType(MediaType.APPLICATION_JSON)
            .content("{\"situacao\":\"EM_ATENDIMENTO\",\"momento\":\"2026-11-20T11:00:00\"}"))
            .andExpect(status().isConflict()).andExpect(jsonPath("$.codigo").value("ATENDIMENTO_INDISPONIVEL"));
        transicao("consultas", primeiro, "CONCLUIDA", "2026-11-20T11:00:00");
        transicao("consultas", segundo, "EM_ATENDIMENTO", "2026-11-20T11:00:00");
    }
    @Test void especializadaExigeCompatibilidade() throws Exception {
        String json = "{\"tipo\":\"ESPECIALIZADA\",\"pacienteId\":1,\"profissionalId\":20,\"inicioPrevisto\":\"2026-11-20T10:00:00\",\"motivo\":\"Revisao\",\"especialidade\":\"Cardiologia\"}";
        mvc.perform(post("/consultas").contentType(MediaType.APPLICATION_JSON).content(json.replace("Cardiologia", "Neurologia")))
            .andExpect(status().isConflict());
        criar("consultas", json);
    }
    @Test void emergenciaFiltraFilaEConclui() throws Exception {
        criar("emergencias", "{\"pacienteId\":2,\"profissionalId\":11,\"entrada\":\"2026-11-20T09:00:00\",\"motivo\":\"Dor\",\"prioridade\":\"BAIXA\"}");
        long id = criar("emergencias", "{\"pacienteId\":1,\"profissionalId\":10,\"entrada\":\"2026-11-20T10:00:00\",\"motivo\":\"Dor\",\"prioridade\":\"CRITICA\"}");
        mvc.perform(get("/emergencias?situacao=AGUARDANDO"))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].prioridade").value("CRITICA"));
        transicao("emergencias", id, "EM_ATENDIMENTO", "2026-11-20T10:01:00");
        transicao("emergencias", id, "CONCLUIDA", "2026-11-20T10:15:00");
        mvc.perform(get("/emergencias?situacao=AGUARDANDO")).andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].prioridade").value("BAIXA"));
    }
    @Test void cirurgiaExigeInicioECirurgiaoERegistraPos() throws Exception {
        String json = cirurgia(1, 30, "10:00", "11:00", "S1");
        mvc.perform(post("/cirurgias").contentType(MediaType.APPLICATION_JSON).content(json.replace(":30", ":10")))
            .andExpect(status().isConflict()).andExpect(jsonPath("$.codigo").value("PROFISSIONAL_INCOMPATIVEL"));
        long id = criar("cirurgias", json);
        mvc.perform(patch("/cirurgias/" + id + "/situacao").contentType(MediaType.APPLICATION_JSON)
            .content("{\"situacao\":\"CONCLUIDA\",\"momento\":\"2026-11-20T11:00:00\"}"))
            .andExpect(status().isConflict());
        transicao("cirurgias", id, "EM_ATENDIMENTO", "2026-11-20T10:05:00");
        transicao("cirurgias", id, "CONCLUIDA", "2026-11-20T11:00:00");
        mvc.perform(patch("/cirurgias/" + id + "/registro").contentType(MediaType.APPLICATION_JSON)
            .content("{\"observacoes\":\"Concluida\",\"observacoesPosOperatorias\":\"Estavel\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.observacoesPosOperatorias").value("Estavel"));
        mvc.perform(get("/consultas/" + id)).andExpect(status().isNotFound());
    }
    private String cirurgia(long paciente, long profissional, String inicio, String fim, String sala) {
        return """
            {"pacienteId":%d,"profissionalId":%d,"inicioPrevisto":"2026-11-20T%s:00",
             "fimPrevisto":"2026-11-20T%s:00","salaCirurgica":"%s","descricao":"Procedimento","tipoCirurgia":"Geral"}
            """.formatted(paciente, profissional, inicio, fim, sala);
    }
    @Test void cirurgiaBloqueiaSobreposicaoELiberaSalaAoCancelar() throws Exception {
        long id = criar("cirurgias", cirurgia(1, 30, "10:00", "11:00", " s1 "));
        var sobreposta = cirurgia(2, 31, "10:30", "11:30", "S1");
        mvc.perform(post("/cirurgias").contentType(MediaType.APPLICATION_JSON).content(sobreposta))
            .andExpect(status().isConflict()).andExpect(jsonPath("$.codigo").value("ATENDIMENTO_INDISPONIVEL"));
        mvc.perform(post("/consultas").contentType(MediaType.APPLICATION_JSON)
            .content(rotina(1, 10).replace("T10:00:00", "T10:30:00")))
            .andExpect(status().isConflict());
        long adjacente = criar("cirurgias", cirurgia(2, 31, "11:00", "12:00", "S1"));
        mvc.perform(get("/cirurgias/" + adjacente)).andExpect(jsonPath("$.salaCirurgica").value("S1"))
            .andExpect(jsonPath("$.fimPrevisto").exists());
        transicao("cirurgias", adjacente, "CANCELADA", null);
        transicao("cirurgias", id, "CANCELADA", null);
        criar("cirurgias", sobreposta);
    }
    @Test void duasCirurgiasConcorrentesNaoReservamAMesmaSala() throws Exception {
        var pool = Executors.newFixedThreadPool(2);
        var prontas = new CountDownLatch(2);
        var largada = new CountDownLatch(1);
        try {
            var primeira = pool.submit(() -> agendarEmParalelo(prontas, largada, 1L, 30L));
            var segunda = pool.submit(() -> agendarEmParalelo(prontas, largada, 2L, 31L));
            assertThat(prontas.await(5, TimeUnit.SECONDS)).isTrue();
            largada.countDown();
            assertThat(java.util.List.of(primeira.get(10, TimeUnit.SECONDS), segunda.get(10, TimeUnit.SECONDS)))
                .containsExactlyInAnyOrder(true, false);
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM reserva_agenda", Long.class)).isEqualTo(1);
        } finally {
            largada.countDown();
            pool.shutdownNow();
        }
    }
    private boolean agendarEmParalelo(CountDownLatch prontas, CountDownLatch largada, long paciente, long profissional)
        throws InterruptedException {
        prontas.countDown();
        if (!largada.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("Sem largada");
        try {
            service.criarCirurgia(new NovaCirurgia(paciente, profissional, inicio, "Procedimento", "Geral",
                null, "S1", inicio.plusHours(1)));
            return true;
        } catch (br.edu.pucminas.hospital.compartilhado.erros.AtendimentoIndisponivelException conflito) {
            return false;
        }
    }
    @Test void serveTelasEScriptsNaMesmaOrigemDaApi() throws Exception {
        mvc.perform(get("/app/consultas.html")).andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("js/atendimentos.js")));
        mvc.perform(get("/app/historico.html")).andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("js/historico.js")));
        for (String script : new String[]{"api", "atendimentos", "historico"}) {
            mvc.perform(get("/app/js/" + script + ".js")).andExpect(status().isOk());
        }
    }
    @Test void rollbackNaoSalvaRegistroClinicoParcial() throws Exception {
        long id = criar("consultas", rotina(1, 10));
        transicao("consultas", id, "EM_ATENDIMENTO", "2026-11-20T10:00:00");
        mvc.perform(patch("/consultas/" + id + "/registro").contentType(MediaType.APPLICATION_JSON)
            .content("{\"observacoes\":\"Nao deve persistir\",\"observacoesPosOperatorias\":\"Incompativel\"}"))
            .andExpect(status().isConflict());
        mvc.perform(get("/consultas/" + id)).andExpect(jsonPath("$.observacoes").doesNotExist());
    }
    @Test void rejeitaEntradasMalformadasEValoresLivres() throws Exception {
        mvc.perform(post("/consultas").contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.campos").isArray());
        mvc.perform(post("/consultas").contentType(MediaType.APPLICATION_JSON).content(rotina(1, 10).replace("ROTINA", "QUALQUER")))
            .andExpect(status().isBadRequest());
        mvc.perform(post("/consultas").contentType(MediaType.APPLICATION_JSON).content(rotina(1, 10).replace("Avaliacao", " ")))
            .andExpect(status().isBadRequest());
        mvc.perform(post("/consultas").contentType(MediaType.APPLICATION_JSON).content(rotina(1, 10).replace("\"motivo\"", "\"campoDesconhecido\"")))
            .andExpect(status().isBadRequest());
        mvc.perform(get("/consultas/abc")).andExpect(status().isBadRequest());
        mvc.perform(get("/consultas?pacienteId=-1")).andExpect(status().isBadRequest());
        mvc.perform(get("/atendimentos/disponibilidade?profissionalId=10")).andExpect(status().isBadRequest());
    }
    @Test void duasRequisicoesConcorrentesReservamApenasUmaVagaNaAgenda() throws Exception {
        var pronto = new CountDownLatch(2);
        var largada = new CountDownLatch(1);
        var pool = Executors.newFixedThreadPool(2);
        Callable<Boolean> tentar = () -> {
            pronto.countDown();
            if (!largada.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("Sem largada");
            try {
                service.criarConsulta(new NovaConsulta(TipoConsulta.ROTINA, 1L, 10L, inicio, "Concorrente", null));
                return true;
            } catch (RegraNegocioException conflito) { return false; }
        };
        try {
            var a = pool.submit(tentar); var b = pool.submit(tentar);
            assertThat(pronto.await(5, TimeUnit.SECONDS)).isTrue();
            largada.countDown();
            assertThat(java.util.List.of(a.get(10, TimeUnit.SECONDS), b.get(10, TimeUnit.SECONDS)))
                .containsExactlyInAnyOrder(true, false);
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM atendimento", Long.class)).isEqualTo(1);
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM reserva_agenda", Long.class)).isEqualTo(1);
        } finally { largada.countDown(); pool.shutdownNow(); }
    }
}
