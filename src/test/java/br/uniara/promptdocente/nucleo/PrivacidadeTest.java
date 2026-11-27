package br.uniara.promptdocente.nucleo;

import br.uniara.promptdocente.nucleo.Modelos.Alerta;
import br.uniara.promptdocente.nucleo.Modelos.Gravidade;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PrivacidadeTest {

    private final Privacidade privacidade = new Privacidade();

    @Test
    void detectaDocumentosContatosENomes() {
        String t = "Adapte para o aluno Pedro Lima. CPF 123.456.789-09, e-mail pai@exemplo.com, "
                + "tel (16) 99999-1234, RA 05222-044.";
        List<String> tipos = privacidade.verificar(t).stream().map(Alerta::tipo).toList();
        assertTrue(tipos.containsAll(List.of("cpf", "email", "telefone", "matricula", "nome")), tipos.toString());
    }

    @Test
    void saudeComNomeEhDadoSensivel() {
        List<Alerta> a = privacidade.verificar("A aluna Ana tem laudo de TDAH");
        assertTrue(a.stream().anyMatch(x -> x.tipo().equals("saude") && x.gravidade() == Gravidade.ALTA));
    }

    @Test
    void saudeSemNomeSoOrienta() {
        List<Alerta> a = privacidade.verificar("Adapte o texto para um aluno com TEA do 7º ano");
        assertEquals(1, a.size());
        assertEquals(Gravidade.INFO, a.get(0).gravidade());
    }

    @Test
    void naoConfundeNumerosDaAulaComDadosPessoais() {
        assertTrue(privacidade.verificar("Crie 3 grupos de 10 alunos para uma aula de 50 minutos.").isEmpty());
    }

    @Test
    void mascaraTudoQueIdentifica() {
        String m = privacidade.mascarar("Aluno João Pedro, CPF 123.456.789-09, RA 05222-044.");
        assertFalse(m.contains("João"));
        assertFalse(m.contains("123.456"));
        assertFalse(m.contains("05222"));
        assertTrue(m.endsWith("."));
    }
}
