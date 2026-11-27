package br.uniara.promptdocente.nucleo;

import br.uniara.promptdocente.nucleo.Modelos.Alerta;
import br.uniara.promptdocente.nucleo.Modelos.Gravidade;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Encontra e mascara dados pessoais de estudantes antes que o prompt seja enviado a uma IA (LGPD).
 * As regras são propositalmente conservadoras: é melhor avisar a mais do que deixar passar.
 */
public class Privacidade {

    private static final Pattern CPF = Pattern.compile("\\b\\d{3}\\.?\\d{3}\\.?\\d{3}-?\\d{2}\\b");
    private static final Pattern EMAIL = Pattern.compile("[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+");
    private static final Pattern TELEFONE = Pattern.compile("\\(?\\b\\d{2}\\)?\\s?9?\\d{4}[-\\s]?\\d{4}\\b");
    private static final Pattern MATRICULA = Pattern.compile(
            "(?i)\\b(RA|matr[ií]cula|registro do aluno)\\s*(n[ºo°.]*)?\\s*:?\\s*\\d[\\d.-]{2,}\\d");
    /** "aluno João", "a aluna Maria Souza", "meu aluno chamado Pedro". */
    private static final Pattern NOME_ALUNO = Pattern.compile(
            "(?i:\\b(alun[oa]|estudante|crian[cç]a|filh[oa])\\s+(chamad[oa]\\s+)?)"
                    + "(\\p{Lu}\\p{Ll}+(\\s+(d[aeo]s?\\s+)?\\p{Lu}\\p{Ll}+)*)");
    private static final Pattern SAUDE = Pattern.compile(
            "(?i)\\b(laudo|diagn[oó]stic\\w*|TEA|autis\\w*|TDAH|defici[eê]ncia|CID[\\s-]?\\w?\\d+|s[ií]ndrome)\\b");

    /** Palavras que começam com maiúscula depois de "aluno" mas não são nomes. */
    private static final List<String> NAO_NOMES = List.of("com", "do", "da", "de", "que", "em", "no", "na",
            "Com", "Do", "Da", "De", "Que", "Em", "No", "Na");

    public List<Alerta> verificar(String texto) {
        List<Alerta> alertas = new ArrayList<>();
        if (Texto.vazio(texto)) {
            return alertas;
        }
        String resto = texto;
        resto = registrar(alertas, CPF, resto, "cpf", Gravidade.ALTA,
                "O texto parece conter um CPF. Retire documentos pessoais antes de enviar à IA.");
        resto = registrar(alertas, EMAIL, resto, "email", Gravidade.ALTA,
                "O texto contém um e-mail. Retire contatos pessoais antes de enviar à IA.");
        resto = registrar(alertas, MATRICULA, resto, "matricula", Gravidade.ALTA,
                "O texto contém um número de matrícula ou RA, que identifica o estudante.");
        registrar(alertas, TELEFONE, resto, "telefone", Gravidade.ALTA,
                "O texto parece conter um telefone. Retire contatos pessoais antes de enviar à IA.");

        boolean temNome = false;
        Matcher m = NOME_ALUNO.matcher(texto);
        while (m.find()) {
            String nome = m.group(3);
            if (NAO_NOMES.contains(nome.split("\\s+")[0])) {
                continue;
            }
            temNome = true;
            alertas.add(new Alerta("nome", Gravidade.MEDIA,
                    "Parece haver o nome de um estudante. Use \"o aluno\" ou \"a aluna\" no lugar do nome.", nome));
        }
        Matcher s = SAUDE.matcher(texto);
        if (s.find()) {
            if (temNome) {
                alertas.add(new Alerta("saude", Gravidade.ALTA,
                        "Informação de saúde ligada a um estudante identificado é dado pessoal sensível (LGPD, art. 11). "
                                + "Descreva só a necessidade pedagógica, sem nome nem diagnóstico.", s.group()));
            } else {
                alertas.add(new Alerta("saude", Gravidade.INFO,
                        "Ao citar laudos ou diagnósticos, descreva a necessidade pedagógica sem identificar o estudante.",
                        s.group()));
            }
        }
        return alertas;
    }

    private String registrar(List<Alerta> alertas, Pattern p, String texto, String tipo, Gravidade g, String msg) {
        Matcher m = p.matcher(texto);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            alertas.add(new Alerta(tipo, g, msg, m.group()));
            m.appendReplacement(sb, " ");
        }
        m.appendTail(sb);
        return sb.toString();
    }

    /** Devolve o texto com os dados pessoais trocados por marcadores. */
    public String mascarar(String texto) {
        if (Texto.vazio(texto)) {
            return texto;
        }
        String t = CPF.matcher(texto).replaceAll("[CPF removido]");
        t = EMAIL.matcher(t).replaceAll("[e-mail removido]");
        t = MATRICULA.matcher(t).replaceAll("[matrícula removida]");
        t = TELEFONE.matcher(t).replaceAll("[telefone removido]");
        Matcher m = NOME_ALUNO.matcher(t);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String nome = m.group(3);
            String trocado = NAO_NOMES.contains(nome.split("\\s+")[0])
                    ? m.group()
                    : m.group().substring(0, m.start(3) - m.start()) + "[nome removido]";
            m.appendReplacement(sb, Matcher.quoteReplacement(trocado));
        }
        m.appendTail(sb);
        return sb.toString();
    }
}
