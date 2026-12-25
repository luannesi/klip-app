# 0001. Capture through Share, without Accessibility

**Status:** Accepted · **Date:** 2026-12-23

## Context

Klip read the browser's address bar and took screenshots through an Accessibility service when the phone was shaken. A banking app started flagging it as a threat.

## Decision

Remove the service and capture only through what Android provides for this purpose: Share, the text selection menu, and the voice widget.

Two alternatives were considered: a double press of the power button, which Motorola allows only for opening the camera, and becoming Android's default assistant, which would replace Gemini.

## Consequences

One or two extra taps per capture. In exchange, no sensitive permissions and nothing watching the screen. The link accompanies a passage only when the source app includes it.
