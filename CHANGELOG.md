# Changelog

Formato baseado em [Keep a Changelog](https://keepachangelog.com/pt-BR/1.1.0/) e [versionamento semântico](https://semver.org/lang/pt-BR/).

## [3.4.2] - 2026-12-25

### Alterado
- O nome do app não tem mais "teste".

## [3.4.1] - 2026-12-24

### Alterado
- Nome sugerido para o repositório de dados: `klip-data`.

## [3.4.0] - 2026-12-24

### Adicionado
- **Enviar para:** compartilhar mostra primeiro os apps da família instalados. O texto lido em um print pode ir para uma lista ou uma nota, e um link vai com o título.

## [3.3.0] - 2026-12-24

### Adicionado
- **Busca dentro dos prints:** o texto das imagens é lido no próprio celular. A linha mostra o trecho achado, e "Texto do print" permite copiar.
- **Etiquetas:** em uma coleta pelas opções, ou em várias de uma vez no Pro. No Pro, também filtram a lista.
- O título do link vem junto quando o app que compartilhou manda.

### Alterado
- O título dos links aparece mesmo sem repositório configurado, tenta de novo quando falta internet e funciona no YouTube.
- A busca não diferencia mais acentos e maiúsculas, e aceita várias palavras.

### Corrigido
- Links do Instagram e do LinkedIn não ficam mais com o título "Instagram" ou "LinkedIn".

## [3.2.0] - 2026-12-23

### Adicionado
- Botão **Colar**: guarda o link ou o texto que você copiou.
- Pro: selecionar várias coletas pelo topo, além de segurar uma delas.

### Alterado
- A tela inicial tem o mesmo desenho em todos os apps da família: busca no topo, lista no meio e dois botões no fim ([ADR 0004](docs/adr/familia/0004-tres-modos-de-uso.md)).
- Zen: o botão é a nota de voz, como nos outros modos; tocar na última coleta abre.

## [3.1.0] - 2026-12-23

### Alterado
- Modos com nomes novos: **Zen**, **Minimal** e **Pro**. Cada um tem agora uma estrutura própria, igual em todos os apps da família ([ADR 0004](docs/adr/familia/0004-tres-modos-de-uso.md)).
- O widget de voz troca o microfone por uma onda sonora.
- Zen: a última coleta em foco e um botão para abrir.
- "Nota de voz" passa para o fim da tela e aparece também no Minimal.
- Coletas novas vão para o repositório com nome no padrão do guia: `2026-12-23_KLIP_youtube-091011-ab12cd34.md`. As já enviadas continuam com o nome que têm.
- O índice automático lê os dois formatos e passa a se chamar `indice-coletas.md`. Quem já o instalou precisa trocar os arquivos ([como fazer](docs/indice-automatico/README.md)).
- Arquivos do repositório renomeados pelo guia de nomenclatura, com conferência na CI ([ADR 0012](docs/adr/familia/0012-especificacoes-e-nomes.md)).

## [3.0.0] - 2026-12-23

O app foi reescrito em Kotlin e Jetpack Compose. Coletas, ajustes e vínculo com o repositório continuam os mesmos.

### Adicionado
- Modo **Ultra minimalista**: só a lista do que você salvou.
- Escolha de tema: sistema, claro ou escuro.
- Lixeira em tela própria, com restaurar, excluir de vez e esvaziar.
- Limpar a busca com um toque e ícone do tipo de cada coleta.

### Alterado
- Novo ícone: o marcador do Lucide, em uma só cor, no padrão novo da família.
- Mesma base dos outros apps da família: tema, componentes, ícones Lucide em linha e tela **Ajustes** ([ADRs](docs/adr/familia/README.md)).
- O modo Completo agora se chama **Avançado**. Quem já o usava continua nele.
- **Ajustes** é uma tela, e "Salvar e testar" grava o repositório e confere a conexão de uma vez.
- O widget de voz usa o microfone, o mesmo ícone de voz dos outros apps.
- Sem sincronização configurada ou com erro, um aviso diz o que fazer.

## [2.6.0] - 2026-12-23

### Removido
- Serviço de Acessibilidade e tudo o que dependia dele: coleta ao agitar, botão dos Ajustes Rápidos, print automático e a lista de apps sem print. Aplicativos de banco podem tratar esse acesso como ameaça.

### Alterado
- Coletar passa a ser sempre por **Compartilhar → Klip**. Para prints, use a captura do Android e compartilhe a imagem.
- "Salvar no Klip" na seleção de texto guarda só o trecho; para levar o link junto, compartilhe a página.
- A linha de status mostra apenas a sincronização. Sem repositório configurado, tocar nela abre os Ajustes.
- A sincronização ocorre ao salvar, ao abrir o app e quando a rede volta, e não mais ao ligar a tela.

## [2.5.0] - 2026-12-22

### Adicionado
- Modos **Minimalista** e **Completo**, em Ajustes. Instalação nova começa no Minimalista; quem atualiza continua no Completo.
- Testes que abrem o app nos dois modos e salvam imagens das telas.

### Alterado
- Novo ícone: a letra "K" em traço claro com a linha cinza da família no meio, com versão de uma cor para ícones temáticos.
- O app passa a se chamar **Klip** (antes, Vexo). O identificador interno não muda.
- Projeto passa a usar Gradle, com a mesma estrutura dos outros apps da família. O identificador `br.luan.coletas` não muda.
- Cores, tamanhos de texto, cantos e filtros seguem os tokens da família.
- A permissão de tirar print é declarada direto no XML, sem o remendo binário da compilação antiga.

### Corrigido
- A descrição na Acessibilidade ainda citava o Google Drive; agora cita o GitHub.

## [2.4.1] - 2026-12-20

### Corrigido
- O widget de nota de voz aparecia retangular, pois o fundo ocupava toda a área do widget. Agora o quadrado grafite é desenhado em uma imagem que mantém a proporção e fica centralizado, mesmo quando a área do widget não é quadrada ou é redimensionada.

## [2.4] - 2026-12-20

### Alterado
- O app passa a se chamar **Vexo** (ícone, título, menu de compartilhar "Salvar no Vexo", Acessibilidade). O identificador interno `br.luan.coletas` continua o mesmo, para atualizar sobre a versão instalada sem perder dados.
- Novo ícone: monograma "V" em linha, com um "V" menor em cinza (adaptativo, com versão monocromática).
- Ícone do bloco das configurações rápidas redesenhado como o mesmo "V".
- Widget de nota de voz: ondas de áudio no lugar do microfone.

## [2.3.1] - 2026-12-20

### Corrigido
- Puxar para baixo não sincronizava: a distância era medida na coordenada da lista, que descia junto com o dedo. Agora usa a coordenada da tela (vale também para o deslize lateral). Limite de soltar reduzido.

## [2.3] - 2026-12-20

### Adicionado
- Sincronização nos dois sentidos com o repositório, ao puxar a lista para baixo (ou tocar em "Sincronizar", agora sempre visível):
  - envia coletas novas e edições de nota;
  - apaga no GitHub o que foi excluído no app (a exclusão vale depois da janela de "Desfazer"; o histórico do Git guarda o conteúdo);
  - baixa coletas que só existem no repositório (outro aparelho, reinstalação), até 60 por vez;
  - aplica edições feitas direto no GitHub (nota, título, link, texto);
  - move para a lixeira o que foi apagado no GitHub.
- Em conflito (editado no app e no GitHub), vale a edição do app.
- O app guarda o sha de cada arquivo sincronizado (banco v5) para saber quem mudou.
- Status mostra "Sincronizado às HH:mm".

### Alterado
- "Enviar agora" virou "Sincronizar".
- Trocar de repositório ou branch em Ajustes zera o histórico de sincronização.
- Restaurar da lixeira reenvia a coleta ao repositório.

## [2.2] - 2026-12-20

### Adicionado
- Miniatura quadrada dos prints nos cards da lista.
- Seleção múltipla: toque longo seleciona; "Todos", "Excluir" e "Cancelar" na barra de seleção. Os itens vão para a lixeira com "Desfazer".
- Arrastar um card para a esquerda exclui (com "Desfazer"); desativado durante a seleção.

### Alterado
- Novo ícone do app em linha, preto e grafite (adaptativo, com versão monocromática para ícones temáticos).
- Ícone do bloco "Coletar" nas configurações rápidas redesenhado em linha.
- Widget de nota de voz quadrado, grafite, com microfone em linha.

## [2.1] - 2026-12-20

### Adicionado
- Título da página nas coletas de link (`og:title` ou `<title>`), buscado no envio; recusa endereços da rede local e segue até 4 redirecionamentos. Pode ser desligado em Ajustes.
- Ao salvar texto selecionado, o app grava também o link da aba do navegador aberta atrás (se for legível).
- Aviso de duplicata: o mesmo link não é salvo duas vezes no mesmo dia.
- Lixeira: excluir move para a lixeira com "Desfazer"; itens são apagados de vez após 30 dias ou manualmente.
- `docs/indice-automatico`: GitHub Actions que gera `INDICE.md` (por dia e por plataforma) no repositório de coletas.

### Alterado
- Banco de dados na versão 4 (colunas `titulo` e `excluido`).
- A busca também procura no título.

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
