# Changelog

Formato baseado em [Keep a Changelog](https://keepachangelog.com/pt-BR/1.1.0/). Versões do app: `versionName` no `AndroidManifest.xml`.

## [1.5] - 2026-12-19
### Alterado
- Widget "Nota de voz" com tamanho mínimo 1x1 e ícone que escala com o widget.

## [1.4] - 2026-12-19
### Adicionado
- Widget "Nota de voz" e botão **Voz**: transcrição em pt-BR (`RecognizerIntent`) salva como texto.

## [1.3] - 2026-12-19
### Adicionado
- Salvar texto selecionado ("Salvar no Coletas") e textos compartilhados sem link.
- Ação "Ver texto" na lista; migração do banco para a versão 2 (coluna `texto`).

## [1.2] - 2026-12-19
### Adicionado
- Receber links e imagens pelo **Compartilhar** do Android, removendo rastreadores (`igsh`, `utm_*`, `fbclid`).

## [1.1] - 2026-12-19
### Alterado
- Envio das coletas ao GitHub (API de conteúdo), em vez do Google Drive; recusa repositórios públicos.
### Corrigido
- Validação do nome do repositório aceitava `../x`.

## [1.0] - 2026-12-16
### Adicionado
- Coleta por agitação e pelo botão dos Ajustes Rápidos: URL do navegador ou print (Acessibilidade).
- Lista por data e plataforma; envio ao Google Drive (Apps Script).
