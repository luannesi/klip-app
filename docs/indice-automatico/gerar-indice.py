#!/usr/bin/env python3
"""Gera indice-coletas.md a partir das coletas (coletas/AAAA-MM-DD/*.md) do repositório de dados."""
import re
import sys
from collections import defaultdict
from pathlib import Path

raiz = Path(sys.argv[1]) if len(sys.argv) > 1 else Path(".")


def campo(texto, nome):
    m = re.search(rf"^- {nome}: (.+)$", texto, re.M)
    return m.group(1).strip() if m else ""


def hora(nome):
    # Nome atual: 2026-12-23_KLIP_youtube-091011-ab12cd34. Antigo: 09-10-11_YouTube_ab12cd34.
    m = re.search(r"-(\d{2})(\d{2})(\d{2})-[0-9a-f]{8}$", nome) or re.match(r"(\d{2})-(\d{2})-(\d{2})_", nome)
    return ":".join(m.groups()) if m else ""


def celula(t):
    return re.sub(r"\s+", " ", t).replace("|", "\\|").strip()


itens = []
for md in sorted((raiz / "coletas").glob("*/*.md")):
    t = md.read_text(encoding="utf-8")
    plataforma = (re.search(r"^# (.+)$", t, re.M) or [None, md.stem.split("_")[1] if "_" in md.stem else "?"])[1].strip()
    citacao = " ".join(l[2:] for l in t.splitlines() if l.startswith("> ")).strip()
    itens.append({
        "dia": md.parent.name, "hora": hora(md.stem), "plataforma": plataforma,
        "titulo": campo(t, "Título"), "url": campo(t, "URL"), "nota": campo(t, "Nota"),
        "print": "![print](" in t, "texto": citacao, "arquivo": md.relative_to(raiz).as_posix(),
    })


def conteudo(i):
    if i["url"]:
        return f"[{celula(i['titulo'] or i['url'])}]({i['url']})"
    if i["print"]:
        return f"[print]({i['arquivo'][:-3]}.jpg)"
    t = i["texto"]
    return celula(t[:140] + ("…" if len(t) > 140 else ""))


itens.sort(key=lambda i: (i["dia"], i["hora"]), reverse=True)
por_dia, por_plat = defaultdict(list), defaultdict(list)
for i in itens:
    por_dia[i["dia"]].append(i)
    por_plat[i["plataforma"]].append(i)

s = ["# Índice das coletas", "", f"Gerado automaticamente. {len(itens)} coletas em {len(por_dia)} dias.", "", "## Por dia", ""]
for dia in sorted(por_dia, reverse=True):
    s += [f"### {dia} ({len(por_dia[dia])})", "", "| Hora | Plataforma | Conteúdo | Nota | Arquivo |", "|---|---|---|---|---|"]
    for i in por_dia[dia]:
        s.append(f"| {i['hora']} | {celula(i['plataforma'])} | {conteudo(i)} | {celula(i['nota'])} | [md]({i['arquivo']}) |")
    s.append("")
s += ["## Por plataforma", ""]
for p in sorted(por_plat, key=lambda k: (-len(por_plat[k]), k.lower())):
    s += [f"### {p} ({len(por_plat[p])})", ""]
    s += [f"- {i['dia']} {i['hora'][:5]} · {conteudo(i)}" + (f" — _{celula(i['nota'])}_" if i["nota"] else "") for i in por_plat[p]]
    s.append("")
(raiz / "INDICE.md").unlink(missing_ok=True)  # nome usado antes
(raiz / "indice-coletas.md").write_text("\n".join(s), encoding="utf-8")
print(f"indice-coletas.md: {len(itens)} coletas")
