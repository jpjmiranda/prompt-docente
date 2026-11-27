package br.uniara.promptdocente.nucleo;

import br.uniara.promptdocente.nucleo.Modelos.ResultadoIA;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Reescrita opcional do prompt por um modelo de linguagem (API da Anthropic).
 * Só funciona com a variável ANTHROPIC_API_KEY configurada; sem ela, o site usa apenas as regras.
 * O texto é sempre mascarado pela classe Privacidade antes de sair do servidor.
 */
public class ClienteIA {

    static final String INSTRUCOES = """
            Você ajuda professores da educação básica brasileira a escrever prompts melhores para ferramentas de IA generativa.
            Reescreva o prompt recebido aplicando o protocolo de quatro passos:
            1) objetivo claro da tarefa; 2) contexto (papel da IA, ano/série, tema, habilidade da BNCC quando couber,
            número de alunos, tempo e recursos disponíveis, formato da resposta e restrições);
            3) checagem (peça gabarito, critérios ou fontes que permitam ao professor conferir o resultado);
            4) autoria (o professor revisa e assume o material final).
            Regras: mantenha a intenção do professor; não invente informações sobre a turma — quando faltar algo,
            use um marcador entre colchetes, como [ano/série]; nunca acrescente nomes ou dados pessoais de alunos;
            escreva em português do Brasil.
            Responda neste formato, sem nenhum outro texto:
            PROMPT MELHORADO:
            <o prompt reescrito, pronto para colar>

            O QUE CONFERIR NA RESPOSTA DA IA:
            - <2 a 4 itens curtos>
            """;

    private final HttpClient http;
    private final ObjectMapper mapper;
    private final Privacidade privacidade;
    private final String chave;
    private final String modelo;
    private final URI url;

    public ClienteIA(ObjectMapper mapper, Privacidade privacidade, String chave, String modelo, String url) {
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        this.mapper = mapper;
        this.privacidade = privacidade;
        this.chave = chave == null ? "" : chave.trim();
        this.modelo = modelo;
        this.url = URI.create(url);
    }

    public boolean disponivel() {
        return !chave.isEmpty();
    }

    public ResultadoIA melhorar(String prompt) {
        if (!disponivel()) {
            throw new IllegalStateException("A melhoria com IA não está configurada neste servidor.");
        }
        if (Texto.vazio(prompt) || prompt.length() > Analisador.LIMITE_CARACTERES) {
            throw new IllegalArgumentException("Envie um prompt de 1 a " + Analisador.LIMITE_CARACTERES + " caracteres.");
        }
        String seguro = privacidade.mascarar(prompt);
        boolean mascarou = !seguro.equals(prompt);
        try {
            ObjectNode corpo = mapper.createObjectNode();
            corpo.put("model", modelo);
            corpo.put("max_tokens", 1500);
            corpo.put("system", INSTRUCOES);
            ObjectNode msg = corpo.putArray("messages").addObject();
            msg.put("role", "user");
            msg.put("content", seguro);

            HttpRequest req = HttpRequest.newBuilder(url)
                    .timeout(Duration.ofSeconds(60))
                    .header("x-api-key", chave)
                    .header("anthropic-version", "2023-06-01")
                    .header("content-type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(corpo)))
                    .build();
            HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() / 100 != 2) {
                throw new IllegalStateException("O serviço de IA respondeu com erro " + resp.statusCode() + ".");
            }
            return new ResultadoIA(extrairTexto(mapper.readTree(resp.body())),
                    mascarou ? "Dados pessoais foram removidos antes do envio à IA." : null);
        } catch (IOException e) {
            throw new IllegalStateException("Não foi possível falar com o serviço de IA.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("A chamada ao serviço de IA foi interrompida.", e);
        }
    }

    static String extrairTexto(JsonNode resposta) {
        StringBuilder sb = new StringBuilder();
        for (JsonNode bloco : resposta.path("content")) {
            if ("text".equals(bloco.path("type").asText())) {
                sb.append(bloco.path("text").asText());
            }
        }
        if (sb.isEmpty()) {
            throw new IllegalStateException("O serviço de IA não devolveu texto.");
        }
        return sb.toString().trim();
    }
}
