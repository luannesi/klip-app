# Coletas

App Android (Java nativo, sem bibliotecas externas) que coleta URLs, prints, textos e notas de voz do celular e os envia a um repositório Git privado pela API do GitHub.

## Funções
- Agitar o celular ou tocar no botão dos Ajustes Rápidos: salva a URL do navegador ou, sem URL, um print (Acessibilidade).
- Compartilhar / "Salvar no Coletas" no menu de seleção: links, imagens e textos.
- Widget "Nota de voz": transcreve a fala (pt-BR) e salva o texto.
- Lista por data com busca, filtros por plataforma e período, e notas; tema claro e escuro.
- Envio automático ao repositório de coletas, com reenvio quando a rede voltar.
- Privacidade: apps sem print, bloqueio opcional com a tela de bloqueio do Android.

## Compilar
Requer JDK 8+, `aapt`, `zipalign`, `apksigner`, `dalvik-exchange` e `android.jar` (API 23).
Crie `segredo.txt` com a senha do keystore e rode `bash build.sh`. A chave `k.jks` é criada na primeira execução.
**Guarde `k.jks` e `segredo.txt` em local seguro, fora do Git.** Sem a mesma chave, o app instalado só pode ser atualizado após desinstalar.

## Testes
`testes/` traz testes em Java puro (extração de links, geração de Markdown e envio contra um GitHub simulado).

## Configuração no app
Ajustes → repositório privado `dono/nome`, branch e token fine-grained com *Contents: Read and write* somente nesse repositório.

## Convenções de desenvolvimento
- Commits no padrão [Conventional Commits](https://www.conventionalcommits.org/pt-br/v1.0.0/): `feat:`, `fix:`, `refactor:`, `docs:`, `test:`, `build:`, `chore:`.
- Um assunto por commit; `CHANGELOG.md` atualizado a cada versão; cada versão marcada com tag `vX.Y` e `versionCode` incrementado.
- Segredos (chave de assinatura, senha, tokens) nunca entram no repositório.
