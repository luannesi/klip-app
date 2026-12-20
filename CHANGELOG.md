# Changelog

Formato baseado em [Keep a Changelog](https://keepachangelog.com/pt-BR/1.1.0/). Versões do app: `versionName` no `AndroidManifest.xml`.

## [2.0] - 2026-12-20
### Adicionado
- Reenvio automático das coletas pendentes quando houver rede (JobScheduler, com espera crescente) e botão **Enviar agora**.
- Lista de apps sem print: bancos, carteiras e gerenciadores de senha vêm bloqueados por padrão; a lista é editável em Ajustes.
- Bloqueio opcional do app com a tela de bloqueio do Android (PIN, padrão ou biometria); a tela fica oculta nos recentes.
- Busca por texto e filtros por plataforma e período (hoje, 7 e 30 dias).
- Nota em cada coleta; editar uma nota já enviada atualiza o arquivo no repositório.
- Botão **Testar conexão** em Ajustes.
### Alterado
- Interface redesenhada: minimalista, com tema claro e escuro seguindo o sistema.
- Erros permanentes (token, permissão, repositório público) não são reenviados sozinhos; só os de rede.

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
