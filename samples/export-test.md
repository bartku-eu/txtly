# Eksport — test kompletny

To jest plik testowy do sprawdzenia **eksportu HTML i PDF** w txtly. Zawiera wszystkie elementy obsługiwane w podglądzie Markdown: formatowanie tekstu, listy, kod, diagramy ASCII oraz wzory LaTeX.

## 1. Formatowanie tekstu

Zwykły akapit z **pogrubieniem**, *kursywą*, `kodem inline` oraz <u>podkreśleniem</u>. Można też zmieniać kolor i rozmiar: <span style="color: #E53935;">czerwony tekst</span>, <span style="color: #1E88E5; font-size: 22px;">większy niebieski</span> i zwykły tekst po nim.

Polskie znaki: ąćęłńóśźż ĄĆĘŁŃÓŚŹŻ — eksport powinien zachować diakrytyki.

## 2. Listy

- Pierwszy punkt listy
- Drugi punkt z **pogrubieniem**
- Trzeci punkt z `kodem`
  - zagnieżdżony punkt nie jest osobnym poziomem, ale powinien się wyświetlić jako tekst

1. Pierwszy krok numerowany
2. Drugi krok numerowany
3. Trzeci krok numerowany

## 3. Diagram ASCII (szeroki)

```text
┌────────────────────┐        ┌────────────────────┐        ┌────────────────────┐
│      Klient        │ ─────▶ │   API Gateway      │ ─────▶ │    Baza danych     │
└────────────────────┘        └────────────────────┘        └────────────────────┘
          ▲                              │                              │
          │                              ▼                              ▼
┌────────────────────┐        ┌────────────────────┐        ┌────────────────────┐
│    Aplikacja       │ ◀───── │      Kolejka       │ ◀───── │      Worker        │
└────────────────────┘        └────────────────────┘        └────────────────────┘
```

Krótki diagram:

```text
┌─────┐   ┌─────┐
│  A  │──▶│  B  │
└─────┘   └─────┘
```

## 4. Wzory matematyczne — inline

Twierdzenie Pitagorasa: $a^2 + b^2 = c^2$. Pole koła: $P = \pi r^2$, obwód: $2\pi r$. Ułamek: $\frac{a}{b}$, pierwiastek: $\sqrt{x}$ oraz $\alpha, \beta, \gamma, \Delta$.

## 5. Wzory blokowe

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
\sqrt{\frac{a}{b}} \quad \text{oraz} \quad \sum_{i=1}^{n} i = \frac{n(n+1)}{2}
$$

## 6. Ceny, dolary i błędna formuła

Koszt: $5 dziś i $10 jutro. Escaped dollar: \$99. Błędna formuła: $\notacommand{}$ powinna wyświetlić się jako tekst zamiast wywalić eksport.

## 7. Długi tekst (test paginacji PDF)

Lorem ipsum dolor sit amet, consectetur adipiscing elit. Sed do eiusmod tempor incididunt ut labore et dolore magna aliqua. Ut enim ad minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat. Duis aute irure dolor in reprehenderit in voluptate velit esse cillum dolore eu fugiat nulla pariatur. Excepteur sint occaecat cupidatat non proident, sunt in culpa qui officia deserunt mollit anim id est laborum.

Lorem ipsum dolor sit amet, consectetur adipiscing elit. Sed do eiusmod tempor incididunt ut labore et dolore magna aliqua. Ut enim ad minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat. Duis aute irure dolor in reprehenderit in voluptate velit esse cillum dolore eu fugiat nulla pariatur. Excepteur sint occaecat cupidatat non proident, sunt in culpa qui officia deserunt mollit anim id est laborum.

Lorem ipsum dolor sit amet, consectetur adipiscing elit. Sed do eiusmod tempor incididunt ut labore et dolore magna aliqua. Ut enim ad minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat. Duis aute irure dolor in reprehenderit in voluptate velit esse cillum dolore eu fugiat nulla pariatur. Excepteur sint occaecat cupidatat non proident, sunt in culpa qui officia deserunt mollit anim id est laborum.

Lorem ipsum dolor sit amet, consectetur adipiscing elit. Sed do eiusmod tempor incididunt ut labore et dolore magna aliqua. Ut enim ad minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat. Duis aute irure dolor in reprehenderit in voluptate velit esse cillum dolore eu fugiat nulla pariatur. Excepteur sint occaecat cupidatat non proident, sunt in culpa qui officia deserunt mollit anim id est laborum.

Lorem ipsum dolor sit amet, consectetur adipiscing elit. Sed do eiusmod tempor incididunt ut labore et dolore magna aliqua. Ut enim ad minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat. Duis aute irure dolor in reprehenderit in voluptate velit esse cillum dolore eu fugiat nulla pariatur. Excepteur sint occaecat cupidatat non proident, sunt in culpa qui officia deserunt mollit anim id est laborum.

Lorem ipsum dolor sit amet, consectetur adipiscing elit. Sed do eiusmod tempor incididunt ut labore et dolore magna aliqua. Ut enim ad minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat. Duis aute irure dolor in reprehenderit in voluptate velit esse cillum dolore eu fugiat nulla pariatur. Excepteur sint occaecat cupidatat non proident, sunt in culpa qui officia deserunt mollit anim id est laborum.

Lorem ipsum dolor sit amet, consectetur adipiscing elit. Sed do eiusmod tempor incididunt ut labore et dolore magna aliqua. Ut enim ad minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat. Duis aute irure dolor in reprehenderit in voluptate velit esse cillum dolore eu fugiat nulla pariatur. Excepteur sint occaecat cupidatat non proident, sunt in culpa qui officia deserunt mollit anim id est laborum.

Lorem ipsum dolor sit amet, consectetur adipiscing elit. Sed do eiusmod tempor incididunt ut labore et dolore magna aliqua. Ut enim ad minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat. Duis aute irure dolor in reprehenderit in voluptate velit esse cillum dolore eu fugiat nulla pariatur. Excepteur sint occaecat cupidatat non proident, sunt in culpa qui officia deserunt mollit anim id est laborum.

Lorem ipsum dolor sit amet, consectetur adipiscing elit. Sed do eiusmod tempor incididunt ut labore et dolore magna aliqua. Ut enim ad minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat. Duis aute irure dolor in reprehenderit in voluptate velit esse cillum dolore eu fugiat nulla pariatur. Excepteur sint occaecat cupidatat non proident, sunt in culpa qui officia deserunt mollit anim id est laborum.

Lorem ipsum dolor sit amet, consectetur adipiscing elit. Sed do eiusmod tempor incididunt ut labore et dolore magna aliqua. Ut enim ad minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat. Duis aute irure dolor in reprehenderit in voluptate velit esse cillum dolore eu fugiat nulla pariatur. Excepteur sint occaecat cupidatat non proident, sunt in culpa qui officia deserunt mollit anim id est laborum.

## 8. Koniec dokumentu

Jeśli widzisz ten nagłówek na końcu eksportu PDF (na kolejnej stronie), paginacja działa poprawnie.
