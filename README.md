# Klip

App Android que guarda links, prints, textos e notas de voz do celular em um repositório Git privado, pela API do GitHub. Kotlin e Jetpack Compose.

## Funções

- **Compartilhar → Klip**, em qualquer app: links, imagens (inclusive prints) e textos. No Chrome, compartilhar um trecho selecionado leva o texto e o link juntos.
- **Salvar no Klip**, no menu de seleção: guarda só o trecho selecionado.
- Widget **Nota de voz**: um toque, e a fala vira texto salvo.
- **Título dos links** e **texto dos prints** lidos sozinhos: a busca encontra palavras dentro das imagens. A leitura é feita no celular.
- **Etiquetas** para separar por projeto ou assunto.
- Lista por dia, com busca, filtros e notas. Arrastar para a esquerda exclui, com Desfazer; a lixeira guarda por 30 dias.
- Sincronização nos dois sentidos: editar ou apagar no GitHub também muda no celular.
- Privacidade: não usa Acessibilidade, só recebe o que você compartilha e pode pedir a tela de bloqueio para abrir.

## Modos de uso

Instalação nova começa no **Minimal**. A troca fica em Ajustes e não apaga nada.

| | Zen | Minimal | Pro |
|---|---|---|---|
| Tela inicial | A última coleta | Busca e coletas por dia | Mais filtros por período, etiqueta e origem |
| Botões | Nota de voz | Colar e Nota de voz | Colar e Nota de voz |
| No topo | Ajustes | Ajustes | Selecionar várias e Ajustes |
| Tocar em uma coleta | Abre | Abre | Mostra as opções |
| Segurar uma coleta | Mostra as opções | Mostra as opções | Seleciona várias |

Compartilhar, "Salvar no Klip" e o widget funcionam em todos os modos.

## Instalar

Baixe o APK em *Releases*, abra no Android e permita instalar de fontes desconhecidas.

## Configurar a sincronização

1. Crie um repositório privado no GitHub, por exemplo `usuario/klip-data`.
2. Crie um token *fine-grained* com acesso só a ele e a permissão *Contents: Read and write*.
3. No Klip, abra Ajustes, preencha os dois e toque em **Salvar e testar**.

O token fica apenas no celular. O app recusa repositório público.

## Estrutura

```
nucleo/    Kotlin puro, testável sem Android: links, Markdown, regras de sincronização e API do GitHub
app/       banco (Db), preferências (Ajustes), sincronização (Envio), entradas (Compartilhar, NotaVoz, VozWidget) e telas (ui)
familia/   tema, componentes, ícones e modos, iguais em todos os apps
```

## Desenvolvimento

JDK 21 e Android SDK. Kotlin e Jetpack Compose, com a mesma base dos outros apps da família.

```bash
./gradlew ktlintCheck testDebugUnitTest   # estilo e testes; imagens das telas em app/build/screenshots
./gradlew :app:assemblePrevia              # versão de teste, que instala ao lado da normal
```

Para testar no celular sem compilar, baixe o APK em *Releases* › **Versão de teste**.

## Documentação

- [Decisões da família](docs/adr/familia/README.md) e [decisões deste app](docs/adr/app/README.md)
- [CONTRIBUTING.md](CONTRIBUTING.md): fluxo, commits, telas novas e base comum
- [situacao-projeto.md](situacao-projeto.md): situação e pendências
- [CHANGELOG.md](CHANGELOG.md): o que mudou em cada versão
- [docs/assinatura-apk.md](docs/assinatura-apk.md): chave de assinatura e publicação

## Autoria

Luan Nesi, com o Claude (Anthropic) como coautor.
