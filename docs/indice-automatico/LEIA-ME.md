# Índice automático das coletas

Gera o arquivo `INDICE.md` no **repositório de coletas** (o que recebe os dados do app), organizado por dia e por plataforma, a cada novo envio.

## Instalação (uma vez, pelo site do GitHub, no repositório de coletas)
1. **Add file → Create new file**, nome `.github/scripts/gerar_indice.py`, cole o conteúdo de `gerar_indice.py` e faça o commit.
2. Crie outro arquivo, `.github/workflows/indice.yml`, com o conteúdo de `indice.yml`, e faça o commit.
3. Em **Actions**, rode **Índice das coletas → Run workflow** uma vez. Depois ele roda sozinho a cada envio do app.

O token do app **não** precisa de permissão extra: quem publica o índice é o próprio GitHub Actions.

## Testar localmente
`python3 gerar_indice.py <pasta-do-repositório-de-coletas>`
