# 0004. Título dos links e texto dos prints

**Situação:** Aceito · **Data:** 24/12/2026

## Contexto

Um link sem nome e um print não dizem o que são, e a busca não os encontra.

## Decisão

- **Título:** vem do app que compartilhou, quando ele manda. Senão, o Klip abre a página e lê o título; no YouTube, usa o serviço de incorporação. Títulos que não dizem nada, como "Instagram", são ignorados. Sem internet, tenta de novo por três dias.
- **Texto dos prints:** é lido no próprio celular com o ML Kit, com o modelo dentro do app. A imagem não sai do aparelho para isso.
- **Etiquetas:** texto livre, sem diferenciar acentos e maiúsculas. No arquivo, a linha `- Etiquetas: tese, para ler`.
- O texto dos prints novos vai para o arquivo da coleta, em um bloco no fim. Os prints que já estavam no repositório são lidos só para a busca no celular, para não gerar uma mudança em cada arquivo antigo.
- Funciona com ou sem repositório configurado.

## Consequências

O app cresce alguns megabytes por causa do reconhecedor. Ele não lê bem letra de mão. O ML Kit envia estatísticas de uso ao Google por padrão; o serviço que as envia foi tirado do app.

O ML Kit foi escolhido por ter português, funcionar sem internet e ser grátis. O Tesseract é aberto, mas mais lento e pior em tela.
