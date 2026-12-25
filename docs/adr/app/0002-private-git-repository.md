# 0002. A private Git repository as the destination

**Status:** Accepted · **Date:** 2026-12-20

## Context

Captures had to live in a place owned by the user, readable without the app and easy to connect to other tools. The first version used Google Drive.

## Decision

Each capture is a Markdown file under `coletas/YYYY-MM-DD/`, with the image next to it, uploaded through the GitHub API with a token restricted to one private repository. The Git SHA allows comparing without downloading.

## Consequences

Full history, readable anywhere. The file name and format cannot change without a migration, because that is how old captures are recognized. A test protects this.
