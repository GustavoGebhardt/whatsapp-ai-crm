---
name: Atende
description: The longer a customer waits, the larger their words.
colors:
  ground: "#ffffff"
  ink: "#0d2118"
  soft: "#51625a"
  line: "#dfe7e2"
  line-strong: "#84988d"
  mint: "#e4f1e9"
  green: "#00573a"
  green-deep: "#003d29"
  danger: "#a3261b"
  selection: "#bfe3cf"
  strip-text: "#35493f"
typography:
  voice:
    fontFamily: Host Grotesk
    fontWeight: 500
    lineHeight: 1.06
  title:
    fontFamily: Host Grotesk
    fontSize: clamp(2rem, 1.5rem + 2vw, 3rem)
    fontWeight: 500
    lineHeight: 1.05
    letterSpacing: -0.04em
  heading:
    fontFamily: Host Grotesk
    fontSize: 1.25rem
    fontWeight: 600
    lineHeight: 1.25
    letterSpacing: -0.025em
  body:
    fontFamily: Host Grotesk
    fontSize: 1rem
    fontWeight: 400
    lineHeight: 1.45
    letterSpacing: -0.01em
  name:
    fontFamily: Host Grotesk
    fontSize: 2rem
  customer-message:
    fontFamily: Host Grotesk
    fontSize: 1.625rem
  customer-message-phone:
    fontFamily: Host Grotesk
    fontSize: 1.375rem
  brand:
    fontFamily: Host Grotesk
    fontSize: 1.1875rem
  rule:
    fontFamily: Host Grotesk
    fontSize: 1.0625rem
  caption:
    fontFamily: Host Grotesk
    fontSize: 0.9375rem
  tab-bar:
    fontFamily: Host Grotesk
    fontSize: 0.875rem
rounded:
  focus: 4px
  input: 10px
  control: 99px
components:
  button-main:
    backgroundColor: "{colors.green}"
    textColor: "{colors.ground}"
    rounded: "{rounded.control}"
    padding: 0.4rem 1.05rem
    height: 2.5rem
  button-line:
    textColor: "{colors.ink}"
    rounded: "{rounded.control}"
    padding: 0.4rem 1.05rem
    height: 2.5rem
---

# Design System: Atende

## Overview

A service desk is people waiting. The queue shows what each of them said, in their own words, and sets the size of the sentence by the time they have waited. Nobody has to read a column of minutes to know who comes first. Everything else is type and hairlines on white.

## Colors

- **Ink** (#0d2118): text. A green so dark it reads as black.
- **Green** (#00573a): the one main button of a view, and focus.
- **Mint** (#e4f1e9): whatever the assistant is doing, such as the strip of conversations it is handling and its own messages. Never decoration.
- **Soft** (#51625a): secondary text. **Line** (#dfe7e2) divides rows, **line strong** (#84988d) outlines controls.
- **Danger** (#a3261b): errors only. Waiting is shown by size, not by red.

## Typography

Host Grotesk, with tabular figures. `.voice` is reserved for what a customer said. Its size comes from the waiting time, a long sentence is allowed to shrink to fit, and it never goes below reading size.

## Layout

- Navigation is a line of text above the page.
- Lists are rows with hairlines. No cards, no sidebar.
- On a phone a row keeps the sentence and its action, and moves the rest to a second line.

## Do's and Don'ts

- Do keep size for waiting time. Nothing else on the queue may be set as large.
- Do write the waiting time next to the sentence, so size is never the only signal.
- Do use one name per screen everywhere: Fila, Conversas, Funil, Simulador, Ajustes.
- Don't add a second accent, avatars, score rings, or cards around content.
- Don't animate anything but a change of state, and stop under reduced motion.
