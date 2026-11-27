package br.uniara.promptdocente.nucleo;

import br.uniara.promptdocente.nucleo.Modelos.PedidoMontagem;
import br.uniara.promptdocente.nucleo.Modelos.ResultadoMontagem;
import br.uniara.promptdocente.nucleo.Modelos.TipoTarefa;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MontadorTest {

    private final Privacidade privacidade = new Privacidade();
    private final Montador montador = new Montador(privacidade);
    private final Analisador analisador = new Analisador(privacidade);

    @Test
    void montaAulaDinamicaCompleta() {
        ResultadoMontagem r = montador.montar(new PedidoMontagem(TipoTarefa.AULA_DINAMICA, "Matemática", "6º ano",
                "frações equivalentes", "EF06MA07", 30, "50 minutos", "papel e dados", "escape room",
                null, null, "Não use celulares."));
        assertTrue(r.prompt().contains("escape room"));
        assertTrue(r.prompt().contains("EF06MA07"));
        assertTrue(analisador.analisar(r.prompt()).nota() >= 90);
        assertFalse(r.checagem().isEmpty());
    }

    @Test
    void todoTipoGeraPromptBemAvaliado() {
        for (TipoTarefa t : TipoTarefa.values()) {
            ResultadoMontagem r = montador.montar(new PedidoMontagem(t, "Ciências", "8º ano", "sistema circulatório",
                    null, 32, "50 minutos", null, null, "Quero algo curto.", null, null));
            assertTrue(analisador.analisar(r.prompt()).nota() >= 55, t + ": " + r.prompt());
        }
    }

    @Test
    void exigeTemaEAno() {
        assertThrows(IllegalArgumentException.class, () -> montador.montar(new PedidoMontagem(
                TipoTarefa.MATERIAL, null, "", "", null, null, null, null, null, null, null, null)));
    }
}
