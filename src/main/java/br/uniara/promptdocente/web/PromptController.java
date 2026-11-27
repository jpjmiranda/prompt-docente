package br.uniara.promptdocente.web;

import br.uniara.promptdocente.nucleo.Analisador;
import br.uniara.promptdocente.nucleo.CatalogoModelos;
import br.uniara.promptdocente.nucleo.ClienteIA;
import br.uniara.promptdocente.nucleo.Modelos.ModeloPrompt;
import br.uniara.promptdocente.nucleo.Modelos.PedidoMontagem;
import br.uniara.promptdocente.nucleo.Modelos.ResultadoAnalise;
import br.uniara.promptdocente.nucleo.Modelos.ResultadoIA;
import br.uniara.promptdocente.nucleo.Modelos.ResultadoMontagem;
import br.uniara.promptdocente.nucleo.Montador;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** API REST consumida pela página (src/main/resources/static). */
@RestController
@RequestMapping("/api")
public class PromptController {

    /** Corpo das requisições que recebem só um prompt. */
    public record PedidoPrompt(String prompt) {
    }

    private final Analisador analisador;
    private final Montador montador;
    private final CatalogoModelos catalogo;
    private final ClienteIA ia;

    public PromptController(Analisador analisador, Montador montador, CatalogoModelos catalogo, ClienteIA ia) {
        this.analisador = analisador;
        this.montador = montador;
        this.catalogo = catalogo;
        this.ia = ia;
    }

    /** Informa à página se o botão "Melhorar com IA" deve aparecer. */
    @GetMapping("/status")
    public Map<String, Object> status() {
        return Map.of("iaDisponivel", ia.disponivel());
    }

    @GetMapping("/modelos")
    public List<ModeloPrompt> modelos() {
        return catalogo.todos();
    }

    @PostMapping("/prompts/analisar")
    public ResultadoAnalise analisar(@RequestBody PedidoPrompt pedido) {
        return analisador.analisar(pedido == null ? null : pedido.prompt());
    }

    @PostMapping("/prompts/montar")
    public ResultadoMontagem montar(@RequestBody PedidoMontagem pedido) {
        return montador.montar(pedido);
    }

    @PostMapping("/prompts/melhorar-ia")
    public ResultadoIA melhorarComIA(@RequestBody PedidoPrompt pedido) {
        return ia.melhorar(pedido == null ? null : pedido.prompt());
    }
}
