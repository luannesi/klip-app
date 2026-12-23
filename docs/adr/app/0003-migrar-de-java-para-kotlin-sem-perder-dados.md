# 0003. Migrar de Java para Kotlin sem perder dados

**Situação:** Aceito · **Data:** 23/12/2026

## Contexto

O Klip era em Java, com telas montadas à mão ([família 0002](../familia/0002-kotlin-e-jetpack-compose-em-todos-os-apps.md)).

## Decisão

Reescrever tudo em Kotlin, com telas em Compose e as regras puras no módulo `nucleo`. O identificador do app, o banco `coletas.db` versão 5, as preferências `cfg`, os nomes das classes citadas no manifesto e o formato no repositório continuam os mesmos.

## Consequências

A versão 3 instala por cima da anterior com tudo no lugar, se assinada com a mesma chave. Testes abrem bancos das versões antigas para garantir. O pacote cresce, por levar o Compose.
