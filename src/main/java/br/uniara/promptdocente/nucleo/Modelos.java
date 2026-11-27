package br.uniara.promptdocente.nucleo;

import java.util.List;

/** Tipos de dados trocados entre o núcleo, a API e a página. */
public final class Modelos {

    private Modelos() {
    }

    /** Um critério de qualidade do prompt (papel, contexto, formato...). */
    public record Criterio(String id, String nome, int peso, boolean atendido, String dica) {
    }

    /** Alerta de privacidade ou de qualidade encontrado no texto. */
    public record Alerta(String tipo, Gravidade gravidade, String mensagem, String trecho) {
    }

    public enum Gravidade { ALTA, MEDIA, INFO }

    /** Resultado completo da análise de um prompt. */
    public record ResultadoAnalise(int nota, String nivel, List<Criterio> criterios, List<Alerta> alertas,
                                   String promptMelhorado, int palavras) {
    }

    /** O que o professor preenche no formulário "Montar do zero". */
    public record PedidoMontagem(TipoTarefa tipo, String disciplina, String anoSerie, String tema,
                                 String habilidadeBncc, Integer numeroAlunos, String duracao, String recursos,
                                 String estrategia, String detalhes, String formato, String restricoes) {
    }

    public record ResultadoMontagem(String prompt, List<String> checagem) {
    }

    public enum TipoTarefa { AULA_DINAMICA, MATERIAL, AVALIACAO, ADAPTACAO_INCLUSAO, OUTRO }

    /** Modelo pronto, vindo do Quadro 1 do artigo. */
    public record ModeloPrompt(String id, String categoria, String titulo, String prompt, List<String> checar) {
    }

    /** Resposta da reescrita feita pela IA. */
    public record ResultadoIA(String texto, String aviso) {
    }
}
