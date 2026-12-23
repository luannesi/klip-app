# 0002. Um repositório Git privado como destino

**Situação:** Aceito · **Data:** 20/12/2026

## Contexto

As coletas precisavam ficar em um lugar do próprio usuário, legível sem o app e fácil de ligar a outras ferramentas. A primeira versão usava o Google Drive.

## Decisão

Cada coleta é um arquivo Markdown em `coletas/AAAA-MM-DD/`, com a imagem ao lado, enviado pela API do GitHub com um token restrito a um repositório privado. O sha do Git serve para comparar sem baixar.

## Consequências

Histórico completo e leitura em qualquer lugar. O formato do nome e do arquivo não pode mudar sem uma migração, pois é assim que as coletas antigas são reconhecidas. Um teste protege isso.
