# Índice automático das coletas

Gera o arquivo `indice-coletas.md` no **repositório de coletas** (o que recebe os dados do app), organizado por dia e por plataforma, a cada novo envio.

## Instalação (uma vez, pelo site do GitHub, no repositório de coletas)
1. **Add file → Create new file**, nome `.github/scripts/gerar-indice.py`, cole o conteúdo de `gerar-indice.py` e faça o commit.
2. Crie outro arquivo, `.github/workflows/gerar-indice.yml`, com o conteúdo de `gerar-indice.yml`, e faça o commit.
3. Em **Actions**, rode **Índice das coletas → Run workflow** uma vez. Depois ele roda sozinho a cada envio do app.

O token do app **não** precisa de permissão extra: quem publica o índice é o próprio GitHub Actions.

## Testar localmente
`python3 gerar-indice.py <pasta-do-repositório-de-coletas>`

## Se você já usava a versão anterior
Apague `.github/scripts/gerar_indice.py` e `.github/workflows/indice.yml` do repositório de coletas depois de criar os arquivos novos. O índice antigo, `INDICE.md`, é removido sozinho.
