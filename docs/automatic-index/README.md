# Automatic index of captures

Generates the `indice-coletas.md` file in the **captures repository** (the one that receives the app's data), organized by day and by platform, on every upload.

## Installation (once, on the GitHub website, in the captures repository)

1. **Add file → Create new file**, name it `.github/scripts/gerar-indice.py`, paste the contents of `gerar-indice.py`, and commit.
2. Create another file, `.github/workflows/gerar-indice.yml`, with the contents of `gerar-indice.yml`, and commit.
3. In **Actions**, run **Captures index → Run workflow** once. From then on, it runs on every upload from the app.

The app's token does **not** need any extra permission: GitHub Actions itself publishes the index.

## Test locally

`python3 gerar-indice.py <captures-repository-folder>`

## If you used the previous version

Delete `.github/scripts/gerar_indice.py` and `.github/workflows/indice.yml` from the captures repository after creating the new files. The old index, `INDICE.md`, is removed automatically.
