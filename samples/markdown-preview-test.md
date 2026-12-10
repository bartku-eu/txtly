# Markdown preview test

Use this file to verify the **Fix diagrams** and **Render math formulas (LaTeX)** options.

## Diagrams

Turn *Fix diagrams* on. The diagram below must not wrap and all borders must line up.
Scroll it horizontally if the screen is narrow.

```text
┌──────────────┐        ┌──────────────┐        ┌──────────────┐
│    Klient    │ ─────▶ │  API gateway │ ─────▶ │   Baza danych│
└──────────────┘        └──────────────┘        └──────────────┘
        ▲                       │                       │
        │                       ▼                       ▼
┌──────────────┐        ┌──────────────┐        ┌──────────────┐
│  Aplikacja   │ ◀───── │    Kolejka   │ ◀───── │   Worker     │
└──────────────┘        └──────────────┘        └──────────────┘
```

Turn it off: the same block falls back to normal wrapping.

## Inline math

Pole koła: $P = \pi r^2$, a obwód: $2\pi r$.

Twierdzenie: $a^2 + b^2 = c^2$.

## Display math

$$
\int_0^1 x^2 \, dx = \frac{1}{3}
$$

$$
\begin{pmatrix} a & b \\ c & d \end{pmatrix}
\begin{pmatrix} x \\ y \end{pmatrix}
=
\begin{pmatrix} ax + by \\ cx + dy \end{pmatrix}
$$

$$
\sqrt{\frac{a}{b}} \quad \alpha, \beta, \gamma, \Delta
$$

## Currency must stay literal

Koszt: $5 dziś i $10 jutro. Escaped dollar: \$99.

## Invalid formula falls back to text

$\notacommand{}$
