# 0004. Link titles and screenshot text

**Status:** Accepted · **Date:** 2026-12-24

## Context

A link without a name and a screenshot do not say what they are, and search cannot find them.

## Decision

- **Title:** taken from the sharing app, when it sends one. Otherwise, Klip opens the page and reads the title; for YouTube, it uses the embed service. Meaningless titles, such as "Instagram", are ignored. Without internet access, it retries for three days.
- **Screenshot text:** recognized on the phone with ML Kit, with the model bundled in the app. The image does not leave the device for this.
- **Tags:** free text, ignoring accents and case. In the file, the line `- Etiquetas: tese, para ler`.
- The text of new screenshots is stored in the capture file, in a block at the end. Screenshots already in the repository are read only for search on the phone, to avoid changing every old file.
- It works with or without a configured repository.

## Consequences

The app grows by a few megabytes because of the recognizer. It does not read handwriting well. ML Kit sends usage statistics to Google by default; the service that sends them was removed from the app.

ML Kit was chosen because it supports Portuguese, works offline, and is free. Tesseract is open source, but slower and less accurate on screen content.
