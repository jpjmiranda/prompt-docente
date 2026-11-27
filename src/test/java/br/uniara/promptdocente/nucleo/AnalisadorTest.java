package br.uniara.promptdocente.nucleo;

import br.uniara.promptdocente.nucleo.Modelos.Criterio;
import br.uniara.promptdocente.nucleo.Modelos.ResultadoAnalise;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnalisadorTest {

    private final Analisador analisador = new Analisador(new Privacidade());

    @Test
    void promptVagoRecebeNotaBaixaEDicas() {
        ResultadoAnalise r = analisador.analisar("faça uma prova de frações");
        assertTrue(r.nota() < 30, "nota " + r.nota());
        assertEquals("Vago", r.nivel());
        assertTrue(r.criterios().stream().filter(c -> !c.atendido()).allMatch(c -> c.dica() != null));
        assertTrue(r.promptMelhorado().contains("[ano/série]"));
        assertTrue(r.alertas().stream().anyMatch(a -> a.tipo().equals("curto")));
    }

    @Test
    void promptCompletoDoArtigoRecebeNotaAlta() {
        String p = "Atue como professor de Matemática do 6º ano. Planeje uma aula de 50 minutos sobre frações "
                + "equivalentes no formato escape room, para 30 alunos divididos em 5 grupos. Inclua a habilidade "
                + "da BNCC trabalhada, o gabarito de cada desafio e apresente o plano em uma tabela. "
                + "Use linguagem adequada a alunos de 11 anos.";
        ResultadoAnalise r = analisador.analisar(p);
        assertEquals(100, r.nota());
        assertTrue(r.criterios().stream().allMatch(Criterio::atendido));
    }

    @Test
    void funcionaSemAcentos() {
        ResultadoAnalise r = analisador.analisar("Atue como professor do 9o ano e elabore uma avaliacao com gabarito");
        assertTrue(atendido(r, "papel"));
        assertTrue(atendido(r, "publico"));
        assertTrue(atendido(r, "checagem"));
    }

    @Test
    void versaoMelhoradaMascaraDadosPessoais() {
        ResultadoAnalise r = analisador.analisar("Crie uma atividade para a aluna Maria Souza, e-mail maria@gmail.com");
        assertFalse(r.promptMelhorado().contains("Maria"));
        assertFalse(r.promptMelhorado().contains("maria@gmail.com"));
    }

    @Test
    void rejeitaPromptVazioOuGrandeDemais() {
        assertThrows(IllegalArgumentException.class, () -> analisador.analisar("  "));
        assertThrows(IllegalArgumentException.class,
                () -> analisador.analisar("a".repeat(Analisador.LIMITE_CARACTERES + 1)));
    }

    private static boolean atendido(ResultadoAnalise r, String id) {
        return r.criterios().stream().anyMatch(c -> c.id().equals(id) && c.atendido());
    }
}
