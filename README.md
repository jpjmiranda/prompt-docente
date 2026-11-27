# Prompt Docente

Site que ajuda professores a escrever prompts melhores para ferramentas de IA generativa (ChatGPT, Gemini, Claude...)
e a conferir o que a IA devolve. Foi feito a partir do estudo *“Utilização de inteligência artificial por docentes de
uma escola pública estadual”* (RECIMA21, v. 7, n. 11, 2026): o protocolo de quatro passos (**objetivo, prompt com
contexto, checagem e autoria**) e os modelos do Quadro 1.

## O que o site faz

| Aba | Função |
|---|---|
| **Analisar meu prompt** | Dá uma nota de 0 a 100 conforme 8 critérios: papel da IA, turma, tarefa, formato, dados da aula, limites, algo para conferir e BNCC. Mostra uma dica para cada critério que falta e uma versão sugerida, com colchetes no que o professor precisa completar. |
| **Montar do zero** | Formulário (tipo de tarefa, ano, tema, BNCC, nº de alunos, duração...) que gera um prompt completo, mais a lista do que conferir na resposta. |
| **Modelos prontos** | Os 6 modelos do Quadro 1 do artigo (aulas dinâmicas, materiais em PDF e provas). |
| **Como checar** | Os quatro passos do protocolo e uma lista rápida de checagem. |

**Privacidade (LGPD):** o site avisa quando o texto tem nome de aluno, CPF, e-mail, telefone, RA ou informação de
saúde, e retira esses dados da versão sugerida. Nada é gravado: não há banco de dados.

**IA opcional:** com a variável `ANTHROPIC_API_KEY` configurada, aparece o botão **Melhorar com IA**, que pede a
reescrita a um modelo de linguagem. Os dados pessoais são retirados **no servidor** antes do envio. Sem a chave, o
site funciona só com as regras.

## Tecnologias

- **Back-end:** Java 21 + Spring Boot 3.3 (API REST)
- **Front-end:** HTML, CSS e JavaScript puros, servidos pelo próprio Spring Boot (`src/main/resources/static`)
- **Testes:** JUnit 5 + MockMvc

## Como rodar

Pré-requisitos: **JDK 21** e **Maven 3.9+** (ou abra a pasta no IntelliJ IDEA / VS Code com Extension Pack for Java).

```bash
mvn spring-boot:run
```

Abra <http://localhost:8080>.

Para rodar os testes: `mvn test`. Para gerar o `.jar`: `mvn package` → `java -jar target/prompt-docente-1.0.0.jar`.

### Ligar a melhoria com IA (opcional)

```bash
# Linux/macOS
export ANTHROPIC_API_KEY="sua-chave"
# Windows (PowerShell)
$env:ANTHROPIC_API_KEY="sua-chave"

mvn spring-boot:run
```

O modelo usado pode ser trocado com `IA_MODELO` (padrão `claude-sonnet-5-5`). A chave fica só no servidor, nunca vai
para o navegador.

### Docker

```bash
docker build -t prompt-docente .
docker run -p 8080:8080 prompt-docente
```

## API

| Método | Rota | Corpo | Resposta |
|---|---|---|---|
| GET | `/api/status` | — | `{ "iaDisponivel": false }` |
| GET | `/api/modelos` | — | lista dos modelos do Quadro 1 |
| POST | `/api/prompts/analisar` | `{ "prompt": "..." }` | nota, nível, critérios, alertas e `promptMelhorado` |
| POST | `/api/prompts/montar` | `{ "tipo": "AULA_DINAMICA", "anoSerie": "6º ano", "tema": "frações", ... }` | `prompt` e lista `checagem` |
| POST | `/api/prompts/melhorar-ia` | `{ "prompt": "..." }` | `texto` e `aviso` (503 se não houver chave) |

Tipos aceitos em `tipo`: `AULA_DINAMICA`, `MATERIAL`, `AVALIACAO`, `ADAPTACAO_INCLUSAO`, `OUTRO`.
Erros voltam como `{ "erro": "mensagem" }`, com status 400 (pedido inválido) ou 503 (IA indisponível).

## Organização do código

```
src/main/java/br/uniara/promptdocente/
├── PromptDocenteApplication.java   inicia o Spring Boot
├── config/NucleoConfig.java        registra as classes do núcleo como beans
├── web/PromptController.java       rotas /api
├── web/TratadorDeErros.java        erros em JSON, em português
└── nucleo/                         regras em Java puro (sem Spring, fáceis de testar)
    ├── Analisador.java             8 critérios, nota e versão sugerida
    ├── Privacidade.java            detecção e máscara de dados pessoais
    ├── Montador.java               monta o prompt a partir do formulário
    ├── CatalogoModelos.java        lê modelos.json
    ├── ClienteIA.java              chamada opcional à API de IA
    ├── Modelos.java                records de entrada e saída
    └── Texto.java                  normalização (minúsculas, sem acento)
src/main/resources/
├── modelos.json                    os 6 modelos do Quadro 1
└── static/                         index.html, estilo.css, app.js
```

As regras ficam em `nucleo/` sem depender do Spring. Para mudar um critério, edite a lista `REGRAS` em
`Analisador.java`: cada regra tem nome, peso, expressão regular (sobre o texto sem acento) e dica.

## Limitações

A análise usa regras sobre o texto, sem entender o conteúdo. Ela verifica se os elementos de um bom prompt estão
presentes, não se a aula proposta é boa. A detecção de dados pessoais também é por padrões: ajuda, mas não substitui
a atenção do professor.
