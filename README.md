# Klip

App Android (Java nativo, sem bibliotecas externas) que coleta URLs, prints, textos e notas de voz do celular e os envia a um repositório Git privado pela API do GitHub.

## Funções
- Compartilhar → Klip, em qualquer app: links, imagens (inclusive prints) e textos.
- "Salvar no Klip" no menu de seleção: salva o trecho selecionado, sem o link da página.
- Widget "Nota de voz": transcreve a fala (pt-BR) e salva o texto.
- Lista por data com busca, filtros por plataforma e período, e notas; tema claro e escuro.
- Envio automático ao repositório de coletas, com reenvio quando a rede voltar.
- Privacidade: não usa Acessibilidade e só recebe o que você compartilha; bloqueio opcional com a tela de bloqueio do Android.

## Modos de uso

Instalação nova começa no **Minimalista**. Trocar de modo não apaga nada.

| | Minimalista | Completo |
|---|---|---|
| Tela | Busca, lista e sincronização | Mais filtros por plataforma e período, seleção múltipla e voz |
| Tocar em uma coleta | Abre | Mostra as opções |
| Segurar uma coleta | Mostra as opções | Seleciona várias |
| Ajustes | Repositório, bloqueio e lixeira | Mais branch e títulos |

## Instalar

Baixe o APK em *Releases*, abra no Android e permita instalar de fontes desconhecidas.

## Configuração no app
Ajustes → repositório privado `dono/nome`, branch e token fine-grained com *Contents: Read and write* somente nesse repositório.

## Desenvolvimento

JDK 17 ou mais novo e Android SDK.

```bash
./gradlew :nucleo:test testDebugUnitTest    # testes; imagens das telas em app/build/screenshots
./gradlew assembleDebug   # APK de teste
```

- [CONTRIBUTING.md](CONTRIBUTING.md): fluxo, commits e versões
- [STATUS.md](STATUS.md): pendências e decisões
- [CHANGELOG.md](CHANGELOG.md): o que mudou em cada versão
- [docs/ASSINATURA.md](docs/ASSINATURA.md): chave de assinatura e publicação
