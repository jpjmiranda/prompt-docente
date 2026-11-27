package br.uniara.promptdocente.nucleo;

import br.uniara.promptdocente.nucleo.Modelos.PedidoMontagem;
import br.uniara.promptdocente.nucleo.Modelos.ResultadoMontagem;
import br.uniara.promptdocente.nucleo.Modelos.TipoTarefa;

import java.util.ArrayList;
import java.util.List;

/** Monta um prompt completo a partir dos campos do formulário, no padrão dos modelos do Quadro 1. */
public class Montador {

    private final Privacidade privacidade;

    public Montador(Privacidade privacidade) {
        this.privacidade = privacidade;
    }

    public ResultadoMontagem montar(PedidoMontagem p) {
        if (p == null || Texto.vazio(p.tema()) || Texto.vazio(p.anoSerie())) {
            throw new IllegalArgumentException("Informe pelo menos o tema e o ano/série.");
        }
        if (p.numeroAlunos() != null && (p.numeroAlunos() < 1 || p.numeroAlunos() > 200)) {
            throw new IllegalArgumentException("O número de alunos deve estar entre 1 e 200.");
        }
        TipoTarefa tipo = p.tipo() == null ? TipoTarefa.OUTRO : p.tipo();
        String disciplina = Texto.vazio(p.disciplina()) ? "[disciplina]" : p.disciplina().trim();
        String ano = p.anoSerie().trim();
        String tema = p.tema().trim();
        String paraAlunos = p.numeroAlunos() == null ? "" : ", para " + p.numeroAlunos() + " alunos";
        String duracao = Texto.vazio(p.duracao()) ? "" : " de " + p.duracao().trim();
        String bncc = Texto.vazio(p.habilidadeBncc()) ? "a habilidade da BNCC trabalhada"
                : "a habilidade da BNCC " + p.habilidadeBncc().trim();

        StringBuilder sb = new StringBuilder();
        sb.append("Atue como professor(a) de ").append(disciplina).append(" do ").append(ano).append(". ");
        switch (tipo) {
            case AULA_DINAMICA -> {
                sb.append("Planeje uma aula").append(duracao).append(" sobre ").append(tema);
                if (!Texto.vazio(p.estrategia())) {
                    sb.append(" no formato \"").append(p.estrategia().trim()).append("\"");
                }
                sb.append(paraAlunos).append(". Inclua: ").append(bncc)
                        .append("; as etapas da aula com o tempo de cada uma; os materiais necessários; ")
                        .append("o papel do professor em cada etapa; e uma atividade final para verificar a aprendizagem. ");
            }
            case MATERIAL -> sb.append("Crie uma folha de atividades para imprimir em A4 sobre ").append(tema)
                    .append(paraAlunos).append(". Inclua cabeçalho com campos para nome, turma e data; ")
                    .append("questões em ordem crescente de dificuldade; espaço para as respostas; ")
                    .append("e o gabarito em página separada. Use fonte legível, de tamanho mínimo 12, ")
                    .append("e um visual que funcione em impressão preto e branco. ");
            case AVALIACAO -> sb.append("Elabore uma avaliação sobre ").append(tema).append(paraAlunos)
                    .append(", com questões variadas: múltipla escolha com situações do cotidiano, ")
                    .append("interpretação de texto, gráfico ou imagem e uma questão-desafio. ")
                    .append("Indique o nível de dificuldade e ").append(bncc).append(" em cada questão ")
                    .append("e inclua a chave de correção, com critérios para as respostas abertas. ");
            case ADAPTACAO_INCLUSAO -> sb.append("Adapte o material abaixo, sobre ").append(tema)
                    .append(", para estudantes com dificuldade de leitura: use frases curtas e vocabulário simples, ")
                    .append("destaque as palavras-chave, sugira uma imagem de apoio para cada parte e crie ")
                    .append("3 perguntas de compreensão. Mantenha os conceitos corretos e não infantilize a linguagem. ");
            case OUTRO -> sb.append("Sobre o tema ").append(tema).append(paraAlunos).append(": ")
                    .append(Texto.vazio(p.detalhes()) ? "[descreva o que você precisa]." : "");
        }
        if (!Texto.vazio(p.detalhes())) {
            sb.append(tipo == TipoTarefa.OUTRO ? "" : "Detalhes: ").append(terminar(p.detalhes())).append(" ");
        }
        if (!Texto.vazio(p.recursos())) {
            sb.append("Considere apenas os recursos disponíveis: ").append(terminar(p.recursos())).append(" ");
        }
        String formato = Texto.vazio(p.formato()) ? formatoPadrao(tipo) : p.formato().trim();
        if (formato != null) {
            sb.append("Apresente a resposta em ").append(terminar(formato)).append(" ");
        }
        if (!Texto.vazio(p.restricoes())) {
            sb.append(terminar(p.restricoes())).append(" ");
        }
        sb.append("Use linguagem adequada à idade dos alunos. Não invente dados, citações ou referências; ")
                .append("se não tiver certeza de alguma informação, avise.");
        if (tipo == TipoTarefa.ADAPTACAO_INCLUSAO) {
            sb.append("\n\n[cole aqui o material, sem nomes ou dados dos alunos]");
        }
        String prompt = privacidade.mascarar(sb.toString());
        return new ResultadoMontagem(prompt, checagem(tipo));
    }

    private static String terminar(String s) {
        String t = s.trim();
        return t.endsWith(".") || t.endsWith("!") || t.endsWith("?") ? t : t + ".";
    }

    private static String formatoPadrao(TipoTarefa tipo) {
        return switch (tipo) {
            case AULA_DINAMICA -> "uma tabela com etapa, tempo, atividade e materiais";
            case AVALIACAO -> "formato pronto para imprimir, com até 2 páginas, seguido da chave de correção";
            default -> null;
        };
    }

    /** O que o professor deve conferir antes de usar o material (coluna "O que checar" do Quadro 1). */
    static List<String> checagem(TipoTarefa tipo) {
        List<String> itens = new ArrayList<>();
        switch (tipo) {
            case AULA_DINAMICA -> {
                itens.add("A habilidade da BNCC citada existe e corresponde ao conteúdo.");
                itens.add("O tempo de cada etapa é realista para a sua turma.");
                itens.add("Os materiais estão disponíveis na escola.");
            }
            case MATERIAL -> {
                itens.add("Valores, contas e gabarito estão corretos.");
                itens.add("A folha continua legível depois de impressa em preto e branco.");
                itens.add("As ilustrações são adequadas e não usam personagens ou marcas.");
            }
            case AVALIACAO -> {
                itens.add("Cada questão está cientificamente correta.");
                itens.add("As alternativas não são ambíguas e só uma está certa.");
                itens.add("Há equilíbrio entre questões fáceis, médias e difíceis.");
            }
            case ADAPTACAO_INCLUSAO -> {
                itens.add("Os conceitos continuam corretos depois da simplificação.");
                itens.add("A adaptação atende à necessidade real do estudante.");
            }
            case OUTRO -> itens.add("O conteúdo está correto e adequado ao ano/série.");
        }
        itens.add("Nenhum nome ou dado pessoal de aluno foi incluído no prompt.");
        itens.add("O material final foi revisado e assumido por você (autoria).");
        return itens;
    }
}
