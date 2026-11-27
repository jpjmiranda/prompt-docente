package br.uniara.promptdocente.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.greaterThan;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "ia.chave=")
@AutoConfigureMockMvc
class PromptControllerTest {

    @Autowired
    MockMvc mvc;

    @Test
    void listaOsSeisModelosDoArtigo() throws Exception {
        mvc.perform(get("/api/modelos")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(6));
    }

    @Test
    void analisaPrompt() throws Exception {
        mvc.perform(post("/api/prompts/analisar").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\":\"Atue como professor do 6º ano e crie uma lista de 5 questões\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nota", greaterThan(0)))
                .andExpect(jsonPath("$.criterios.length()").value(8));
    }

    @Test
    void promptVazioDevolve400ComMensagem() throws Exception {
        mvc.perform(post("/api/prompts/analisar").contentType(MediaType.APPLICATION_JSON).content("{\"prompt\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro").exists());
    }

    @Test
    void montaPrompt() throws Exception {
        mvc.perform(post("/api/prompts/montar").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipo\":\"AVALIACAO\",\"anoSerie\":\"8º ano\",\"tema\":\"sistema circulatório\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.prompt").exists())
                .andExpect(jsonPath("$.checagem.length()", greaterThan(0)));
    }

    @Test
    void semChaveAIaFicaIndisponivel() throws Exception {
        mvc.perform(get("/api/status")).andExpect(jsonPath("$.iaDisponivel").value(false));
        mvc.perform(post("/api/prompts/melhorar-ia").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\":\"crie uma prova\"}"))
                .andExpect(status().isServiceUnavailable());
    }
}
