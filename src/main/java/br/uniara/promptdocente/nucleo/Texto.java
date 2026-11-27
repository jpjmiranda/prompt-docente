package br.uniara.promptdocente.nucleo;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/** Utilitários de texto usados pelas regras de análise. */
public final class Texto {

    private static final Pattern ACENTOS = Pattern.compile("\\p{M}+");

    private Texto() {
    }

    /** Minúsculas e sem acentos, para que as regras funcionem com ou sem acentuação. */
    public static String normalizar(String s) {
        if (s == null) {
            return "";
        }
        String semAcento = ACENTOS.matcher(Normalizer.normalize(s, Normalizer.Form.NFD)).replaceAll("");
        return semAcento.toLowerCase(Locale.ROOT);
    }

    public static boolean vazio(String s) {
        return s == null || s.isBlank();
    }

    public static int contarPalavras(String s) {
        if (vazio(s)) {
            return 0;
        }
        return s.trim().split("\\s+").length;
    }
}
