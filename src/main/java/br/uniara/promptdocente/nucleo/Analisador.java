package br.uniara.promptdocente.nucleo;

import br.uniara.promptdocente.nucleo.Modelos.Alerta;
import br.uniara.promptdocente.nucleo.Modelos.Criterio;
import br.uniara.promptdocente.nucleo.Modelos.Gravidade;
import br.uniara.promptdocente.nucleo.Modelos.ResultadoAnalise;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Avalia um prompt escrito por um professor segundo o protocolo de quatro passos do estudo
 * (objetivo, prompt com contexto, checagem e autoria) e sugere uma versão mais completa.
 * As regras trabalham sobre o texto sem acentos e em minúsculas.
 */
public class Analisador {

    public static final int LIMITE_CARACTERES = 8000;

    private record Regra(String id, String nome, int peso, Pattern padrao, String dica) {
    }

    private static final List<Regra> REGRAS = List.of(
            new Regra("papel", "Papel da IA", 15,
                    Pattern.compile("\\b(atue|aja|trabalhe) como\\b|\\bvoce e (um|uma)\\b|\\bassuma o papel\\b"
                            + "|\\bcomo (um |uma )?(professor|professora|especialista|coordenador|pedagog)"),
                    "Diga quem a IA deve ser. Ex.: \"Atue como professor de Ciências do 8º ano\"."),
            new Regra("publico", "Turma e público", 20,
                    Pattern.compile("\\b\\d{1,2}\\s*(º|°|o|a|ª)?\\s*ano\\b|\\bensino (fundamental|medio)\\b|\\beja\\b"
                            + "|educacao infantil|\\b\\d{1,2}\\s*(º|°|a|ª)?\\s*serie\\b|alunos de \\d+ anos|\\banos de idade\\b"),
                    "Informe o ano/série e, se fizer diferença, a idade ou o perfil da turma."),
            new Regra("tarefa", "Tarefa clara", 15,
                    Pattern.compile("\\b(crie|elabore|planeje|adapte|gere|escreva|transforme|monte|produza|prepare"
                            + "|sugira|liste|resuma|corrija|organize|faca|desenvolva|proponha|explique|revise"
                            + "|reescreva|formule|construa|apresente|compare)\\b"),
                    "Comece com um verbo de ação: crie, elabore, planeje, adapte, transforme..."),
            new Regra("formato", "Formato da resposta", 15,
                    Pattern.compile("\\btabela\\b|\\blista\\b|\\btopicos\\b|passo a passo|\\bformato\\b|\\ba4\\b"
                            + "|\\bimprimir\\b|\\bpdf\\b|\\bcabecalho\\b|\\bcolunas?\\b|\\bquadro\\b|\\bslides?\\b"
                            + "|\\b\\d+\\s*(questoes|paginas?|paragrafos|etapas|estacoes|desafios|perguntas|itens|fases)\\b"),
                    "Diga como quer receber: tabela, lista numerada, folha A4, número de questões..."),
            new Regra("detalhes", "Dados concretos da aula", 10,
                    Pattern.compile("\\b\\d+\\s*(alunos|estudantes|minutos|min|aulas?|grupos|duplas|horas?|semanas?)\\b"),
                    "Inclua números: quantos alunos, quanto tempo, quantos grupos."),
            new Regra("restricoes", "Limites e cuidados", 10,
                    Pattern.compile("\\bnao (use|utilize|inclua|altere|invente|cite|ultrapasse|infantilize)\\b|\\bsem (usar|uso|laboratorio|internet|computador)"
                            + "|\\bevite\\b|\\bmantenha\\b|\\blinguagem (simples|adequada|acessivel|clara)\\b"
                            + "|\\bno maximo\\b|\\bno minimo\\b|\\bate \\d+\\b|\\bbaixo custo\\b|\\bdeve caber\\b"),
                    "Diga o que evitar e os limites: linguagem, tamanho, recursos que a escola não tem."),
            new Regra("checagem", "Algo para conferir", 10,
                    Pattern.compile("\\bgabarito\\b|chave de correcao|criterios? (de|para) (correcao|avaliacao)|\\bfontes?\\b"
                            + "|\\breferencias\\b|\\bjustifique\\b|\\bresposta esperada\\b|\\bcriterio simples\\b"),
                    "Peça gabarito, critérios ou fontes: isso facilita conferir o que a IA produziu."),
            new Regra("bncc", "Habilidade da BNCC", 5,
                    Pattern.compile("\\bbncc\\b|\\b(ef|em)\\d{2}[a-z]{2,3}\\d{2,3}\\b|\\bhabilidade\\b"),
                    "Se quiser alinhar ao currículo, cite a habilidade da BNCC (ex.: EF09MA09).")
    );

    private final Privacidade privacidade;

    public Analisador(Privacidade privacidade) {
        this.privacidade = privacidade;
    }

    public ResultadoAnalise analisar(String prompt) {
        if (Texto.vazio(prompt)) {
            throw new IllegalArgumentException("Escreva ou cole um prompt para analisar.");
        }
        if (prompt.length() > LIMITE_CARACTERES) {
            throw new IllegalArgumentException("O prompt passa de " + LIMITE_CARACTERES + " caracteres.");
        }
        String norm = Texto.normalizar(prompt);
        List<Criterio> criterios = new ArrayList<>();
        int nota = 0;
        for (Regra r : REGRAS) {
            boolean ok = r.padrao().matcher(norm).find();
            if (ok) {
                nota += r.peso();
            }
            criterios.add(new Criterio(r.id(), r.nome(), r.peso(), ok, ok ? null : r.dica()));
        }

        List<Alerta> alertas = new ArrayList<>(privacidade.verificar(prompt));
        int palavras = Texto.contarPalavras(prompt);
        if (palavras < 12) {
            alertas.add(new Alerta("curto", Gravidade.INFO,
                    "O prompt está muito curto. Prompts curtos costumam gerar respostas genéricas.", null));
        }
        return new ResultadoAnalise(nota, nivel(nota), criterios, alertas, melhorar(prompt, criterios), palavras);
    }

    static String nivel(int nota) {
        if (nota >= 80) {
            return "Completo";
        }
        if (nota >= 55) {
            return "Bom, mas pode melhorar";
        }
        if (nota >= 30) {
            return "Básico";
        }
        return "Vago";
    }

    /**
     * Versão estruturada: mantém o texto do professor como tarefa e acrescenta, entre colchetes,
     * só o que faltou. Dados pessoais são mascarados.
     */
    String melhorar(String prompt, List<Criterio> criterios) {
        String tarefa = privacidade.mascarar(prompt.trim());
        StringBuilder sb = new StringBuilder();
        if (falta(criterios, "papel")) {
            sb.append("Atue como professor(a) de [disciplina] experiente na educação básica.\n\n");
        }
        List<String> contexto = new ArrayList<>();
        if (falta(criterios, "publico")) {
            contexto.add("turma do [ano/série]");
        }
        if (falta(criterios, "detalhes")) {
            contexto.add("[número] alunos e [tempo disponível] de aula");
        }
        if (!contexto.isEmpty()) {
            sb.append("Contexto: ").append(String.join(", ", contexto))
                    .append("; recursos disponíveis: [ex.: quadro, impressora, celulares].\n\n");
        }
        sb.append("Tarefa: ").append(tarefa).append("\n");
        if (falta(criterios, "bncc")) {
            sb.append("Relacione a atividade à habilidade da BNCC [código, se souber].\n");
        }
        if (falta(criterios, "formato")) {
            sb.append("\nFormato da resposta: [ex.: tabela com etapas e tempo / lista numerada / folha A4 para imprimir].\n");
        }
        sb.append("\nCuidados: ");
        if (falta(criterios, "restricoes")) {
            sb.append("use linguagem adequada à idade dos alunos; ");
        }
        sb.append("não invente dados, citações ou referências; se não tiver certeza de algo, avise.\n");
        if (falta(criterios, "checagem")) {
            sb.append("Inclua o gabarito ou os critérios de correção e indique o que devo conferir antes de usar o material.\n");
        }
        return sb.toString().trim();
    }

    private static boolean falta(List<Criterio> criterios, String id) {
        return criterios.stream().anyMatch(c -> c.id().equals(id) && !c.atendido());
    }
}
