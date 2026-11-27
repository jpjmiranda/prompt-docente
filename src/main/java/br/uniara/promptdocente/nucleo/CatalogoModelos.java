package br.uniara.promptdocente.nucleo;

import br.uniara.promptdocente.nucleo.Modelos.ModeloPrompt;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;

/** Modelos prontos de prompt (Quadro 1 do artigo), lidos de modelos.json. */
public class CatalogoModelos {

    private final List<ModeloPrompt> modelos;

    public CatalogoModelos(ObjectMapper mapper) {
        try (InputStream in = CatalogoModelos.class.getResourceAsStream("/modelos.json")) {
            if (in == null) {
                throw new IllegalStateException("Arquivo modelos.json não encontrado no classpath.");
            }
            this.modelos = List.copyOf(mapper.readValue(in, new TypeReference<List<ModeloPrompt>>() {
            }));
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível ler modelos.json", e);
        }
    }

    public List<ModeloPrompt> todos() {
        return modelos;
    }
}
