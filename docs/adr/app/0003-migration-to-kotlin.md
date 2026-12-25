# 0003. Migrate from Java to Kotlin without losing data

**Status:** Accepted · **Date:** 2026-12-23

## Context

Klip was written in Java, with hand-built screens ([family 0002](../family/0002-kotlin-and-compose.md)).

## Decision

Rewrite everything in Kotlin, with Compose screens and pure rules in the `nucleo` module. The application ID, the `coletas.db` database at version 5, the `cfg` preferences, the names of the classes cited in the manifest, and the repository format stay the same.

## Consequences

Version 3 installs over the previous one with everything in place, if signed with the same key. Tests open databases from older versions to guarantee it. The package grows because it now ships Compose.
