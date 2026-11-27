package br.uniara.promptdocente.config;

import br.uniara.promptdocente.nucleo.Analisador;
import br.uniara.promptdocente.nucleo.CatalogoModelos;
import br.uniara.promptdocente.nucleo.ClienteIA;
import br.uniara.promptdocente.nucleo.Montador;
import br.uniara.promptdocente.nucleo.Privacidade;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Registra as classes do núcleo (Java puro) como beans do Spring. */
@Configuration
public class NucleoConfig {

    @Bean
    Privacidade privacidade() {
        return new Privacidade();
    }

    @Bean
    Analisador analisador(Privacidade privacidade) {
        return new Analisador(privacidade);
    }

    @Bean
    Montador montador(Privacidade privacidade) {
        return new Montador(privacidade);
    }

    @Bean
    CatalogoModelos catalogoModelos(ObjectMapper mapper) {
        return new CatalogoModelos(mapper);
    }

    @Bean
    ClienteIA clienteIA(ObjectMapper mapper, Privacidade privacidade,
                        @Value("${ia.chave:}") String chave,
                        @Value("${ia.modelo}") String modelo,
                        @Value("${ia.url}") String url) {
        return new ClienteIA(mapper, privacidade, chave, modelo, url);
    }
}
