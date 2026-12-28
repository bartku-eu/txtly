# Design.md — Shared Design System and Platform Profiles

## 1. Purpose and principles

All applications should feel like members of one product family while
respecting the platform they run on.

Shared principles:

- clean, minimal and functional;
- flat, restrained colour with clear hierarchy;
- subtle borders and surfaces instead of heavy decoration;
- no unnecessary gradients, glow, excessive blur or generic
  "AI-looking" effects;
- consistent spacing, iconography and interaction states;
- supplied project branding is used as provided.

Desktop and Android are different platforms. The shared system defines
tokens and intent; the platform profiles define how those tokens are
applied. Do not force desktop window chrome or desktop interaction
patterns onto Android.

## 2. Units and measurement

- Desktop (Avalonia): use device-independent pixels (DIP). Let the
  framework and OS apply DPI scaling. Never hard-code physical pixels.
- Android: use `dp` for layout and `sp` for text. Respect the user's font
  scale and display size.
- Do not convert DIP to pixels manually for Windows scaling.
- Do not copy a desktop pixel value directly into an Android dimension;
  map it to the nearest value in the mobile scale.

## 3. Shared tokens

### 3.1 Spacing scale

| Token | Desktop | Android |
|---|---:|---:|
| `space-1` | 4 DIP | 4 dp |
| `space-2` | 8 DIP | 8 dp |
| `space-3` | 12 DIP | 12 dp |
| `space-4` | 16 DIP | 16 dp |
| `space-6` | 24 DIP | 24 dp |
| `space-8` | 32 DIP | 32 dp |

Desktop page padding: 20 DIP horizontal, 16 DIP vertical; compact 12 DIP.
Android screen margin: 16 dp; compact 12 dp.

### 3.2 Corner radii

| Token | Desktop | Android |
|---|---:|---:|
| `radius-small` | 4 DIP | 4 dp |
| `radius-control` | 6 DIP | 8 dp |
| `radius-card` | 10 DIP | 12 dp |
| `radius-dialog` | 12 DIP | 16–28 dp (Material 3) |

### 3.3 Typography roles

| Role | Desktop | Android |
|---|---|---|
| Page title | 22 DIP semibold | 24 sp (headline small) |
| Section heading | 16 DIP semibold | 22 sp (title large) |
| Card/list heading | 14 DIP medium | 16 sp (title medium) |
| Body / control text | 13 DIP regular | 14–16 sp (body medium/large) |
| Secondary / help | 12 DIP regular | 14 sp (body medium) |
| Compact metadata | 11 DIP regular | 11–12 sp (label small) |

Use weight, spacing and colour for hierarchy rather than excessive font
sizes. Allow wrapping; do not truncate important labels. Support OS text
scaling.

### 3.4 Semantic colours

Define semantic roles, not per-view colours:

- application background;
- primary surface;
- elevated surface;
- primary text;
- secondary text;
- muted/disabled text;
- border/divider;
- accent;
- accent foreground;
- success;
- warning;
- error;
- focus.

Desktop: map roles to Avalonia theme resources.
Android: map roles to a Material 3 colour scheme generated from the
project's brand seed. Dynamic colour may be offered as an option, but the
app must remain usable with the brand scheme.

Use sufficient contrast in both themes. Do not assume a light-theme
colour works on a dark surface. Apply the roles consistently to windows,
dialogs, menus, notifications and custom controls.

### 3.5 Icon sizes

| Context | Desktop | Android |
|---|---|---|
| Standard inline icon | 16 DIP | 24 dp |
| Prominent/feature icon | 20–24 DIP | 24–32 dp |
| Icon button target | 32 × 32 DIP | at least 48 × 48 dp |

Use one consistent icon family per application. Do not mix emoji,
unrelated packs or inconsistent stroke weights in the main UI.

## 4. Themes

Every application supports:

- Light;
- Dark;
- System (follow the OS preference).

Provide a persistent user setting for theme selection. Apply the theme
to windows, dialogs, menus, notifications, custom controls and system
bars.

Android: configure the status and navigation bar appearance for the
active theme and edge-to-edge layout. Do not leave a light app with dark
system-bar icons or a mismatched navigation bar.

## 5. Desktop profile (Avalonia)

### 5.1 Window chrome

- Use a custom-drawn or custom-styled title bar that belongs to the
  application. Do not ship the generic, unmodified OS title bar as the
  final appearance.
- The title bar must flow into the main window surface: matching
  background, border, corner treatment and visual language.
- Keep a 40 DIP title-bar baseline unless the layout has an approved
  reason to differ.
- Implement window dragging, double-click maximise/restore, system menu
  where appropriate, minimise, maximise/restore and close.
- Keep window controls icon-only and aligned, with comfortable hit
  targets.
- Do not imitate a different OS. Do not imitate Windows chrome on Linux
  when it harms native usability.
- If the framework or window manager imposes a limitation, document it;
  do not silently ship a generic title bar as an equivalent solution.

### 5.2 Window dimensions

| Element | Baseline |
|---|---:|
| Minimum window size | 640 × 420 DIP |
| Preferred initial size | 1000 × 680 DIP |
| Compact utility initial size | 760 × 520 DIP |
| Standard page horizontal padding | 20 DIP |
| Standard page vertical padding | 16 DIP |
| Compact page padding | 12 DIP |
| Standard section gap | 16 DIP |
| Small gap | 4 DIP |
| Large section gap | 24 DIP |
| Standard control height | 36 DIP |
| Compact control height | 30 DIP |
| Large primary action height | 40 DIP |
| Standard icon button | 32 × 32 DIP |
| Focus outline | 2 DIP |

Do not force the preferred initial size on a small utility. The window
must remain usable at the minimum size, or the project must document a
justified larger minimum.

### 5.3 Controls

- Buttons: 36 DIP standard, 40 DIP primary, 6 DIP radius. Provide
  primary, secondary, subtle and destructive variants. Avoid multiple
  competing primary buttons in one group.
- Text fields: 36 DIP, 6 DIP radius, 10 DIP internal horizontal padding.
  Labels, placeholders, validation and focus states are consistent.
- Dropdowns: match text fields in height, padding, border and focus.
- Cards: 10 DIP radius, 16 DIP padding (12 DIP compact), subtle contrast
  or 1 DIP border. Avoid heavy shadows.
- Tabs: 36 DIP baseline; clear selected, hover and inactive states. Do
  not duplicate a tab's function in a second navigation system.
- Lists and tables: consistent row heights and alignment; clear empty,
  loading, selected and error states.
- Sidebar: if used, always offer a full mode with icons and text labels.
  An icon-only mode may be an additional option, never the only mode.

### 5.4 Scrollbars

Use scrollbars only where content genuinely scrolls. Prefer layouts that
fit their content and avoid nested scroll regions without a clear
reason.

When a scrollbar is necessary:

- use a slim, visually quiet idle state;
- auto-hide or fade it when the region is idle, and show it while
  scrolling;
- expand the thickness smoothly on hover;
- keep a comfortable hit target even when the thumb is narrow;
- do not shift content when the scrollbar expands;
- keep thumb, track, hover and pressed colours consistent with the theme;
- preserve keyboard, wheel, touchpad and accessibility support.

### 5.5 Navigation and layout

- Do not add a sidebar unless it provides genuine value.
- Use browser-like tabs when multiple persistent workspaces or documents
  are useful.
- Avoid duplicate navigation and redundant controls.
- Prefer flexible layout containers over fixed positioning.
- Allow content to scroll rather than clipping controls.
- Keep primary actions easy to find and secondary actions quieter.
- Support common DPI scaling levels.

### 5.6 Keyboard and focus

- Support keyboard navigation, logical tab order and visible focus.
- Provide sensible shortcuts for frequent actions.
- Do not rely on colour alone to communicate status.
- Ensure dialogs trap focus appropriately and restore it on close.

## 6. Mobile profile (MAUI and Jetpack Compose Android)

### 6.1 Platform conventions first

Android applications must look and behave like Android applications:

- use Material 3 components and patterns;
- use the system status and navigation bars, not a custom desktop-style
  title bar;
- support the system back gesture and the predictive back behaviour
  where available;
- respect safe areas, display cutouts, gesture insets and edge-to-edge
  layout;
- do not imitate Windows or macOS chrome.

### 6.2 Touch targets and layout

- Minimum touch target: 48 × 48 dp.
- Standard button height: 40–48 dp; primary actions may be 48–56 dp.
- Screen margin: 16 dp; compact 12 dp.
- Section gap: 16–24 dp.
- Use `sp` for text so the user's font scale is respected.
- Test at compact phone widths, large phones and tablets where the
  project supports them.
- Allow content to scroll; never clip controls to fit.

### 6.3 System bars and edge-to-edge

- Draw behind the system bars only when the layout handles insets
  correctly.
- Apply the correct status-bar icon appearance for the active theme.
- Keep primary actions clear of the navigation bar and gesture area.
- Do not hide essential navigation in a way that traps the user.

### 6.4 Navigation

- Use bottom navigation for a small number of top-level destinations.
- Use a navigation drawer for a larger or less frequent set.
- Use top tabs only when the content model genuinely has sibling
  sections.
- Do not duplicate the same destination in bottom navigation and a
  drawer.
- Preserve back-stack behaviour and state restoration.

### 6.5 Typography and colour

- Use the Material 3 type scale mapped from the shared roles in section
  3.3.
- Use a Material 3 colour scheme generated from the project's brand
  seed.
- Support Light, Dark and System themes.
- Maintain contrast in both themes; do not rely on colour alone.
- Avoid tiny text; respect the user's font scale.

### 6.6 Controls

- Buttons: filled for the primary action, tonal/outlined/text for
  secondary actions. Avoid multiple competing filled buttons in one
  group.
- Text fields: Material 3 outlined or filled fields, consistent across
  the app; show errors next to the field.
- Cards: Material 3 filled, elevated or outlined; 12 dp radius baseline.
- Lists: clear row height, touch feedback, selected state and empty
  state.
- Dialogs: Material 3 dialog; destructive actions are visually distinct
  and confirmed.
- Snackbars and toasts: concise, not the only channel for important
  errors.

### 6.7 Interaction states

Android has no hover state. Provide:

- pressed/ripple;
- focused (keyboard/TV where relevant);
- selected;
- disabled;
- error/validation.

Do not copy desktop hover-only affordances. Every action must be
reachable by touch and, where relevant, by keyboard or accessibility
services.

### 6.8 Motion

Use short, purposeful Material motion. Avoid long decorative animations
that delay the user. Respect the system's reduced-motion setting where
the framework exposes it.

## 7. Shared component expectations

### Buttons

- One clear primary action per visual group.
- Disabled state is visibly distinct but readable.
- Destructive actions use the error role and, where irreversible, a
  confirmation.

### Text fields

- Consistent height, padding, border and focus treatment within a
  platform.
- Labels and placeholders are not confused.
- Validation messages are concise and placed near the field.
- Support keyboard focus, selection and accessible labels.

### Menus and selectors

- Readable spacing and a clear selected/hover state.
- Desktop: option highlight has a small horizontal inset and rounded
  corners; it must not touch the menu's outer edges.
- Android: use the platform menu/dropdown pattern; do not imitate a
  desktop menu.

### Cards and panels

- Group related information; do not wrap every small control in a card.
- Hover, pressed, selected and focus feedback respects the card's
  rounded shape on desktop.
- Do not show a square overlay that ignores the corner radius.
- Keep geometry stable between states.

### Dialogs

- Clear title, body and actions.
- One primary action; cancel is easy to find.
- Destructive actions are explicit.
- Desktop: modal focus is trapped; Android: back dismisses according to
  the platform convention.

### Empty, loading and error states

Every list, table and data view provides:

- a clear empty state with the next useful action;
- a loading state that does not block the whole app unnecessarily;
- an error state with a concise message and a recovery action.

## 8. Accessibility

All interactive controls provide, as applicable:

- normal;
- hover (desktop);
- pressed;
- focused;
- disabled;
- selected/checked;
- validation/error.

Support:

- keyboard navigation and visible focus on desktop;
- touch targets and TalkBack content descriptions on Android;
- meaningful accessible names;
- logical reading and tab order;
- contrast of at least 4.5:1 for body text and 3:1 for large text and
  graphical objects;
- no colour-only status communication.

## 9. Visual verification

### Avalonia

Use Avalonia.Headless with Skia rendering to capture the real application
UI. Capture:

- the main window and navigation;
- key controls and representative content;
- Light and Dark themes;
- compact layouts where relevant.

Inspect the screenshots for layout, clipping, typography, spacing, theme
and control defects. Headless screenshots do not verify native window
chrome, compositor effects, GPU rendering, real DPI or real input.

### Android

This applies to Kotlin/Jetpack Compose. MAUI has no automated UI
rendering path in this environment; the owner verifies the APK on a real
device.

Use JVM screenshot tests (Robolectric + Roborazzi) to capture Compose
screens. Capture:

- main screens and navigation;
- Light and Dark themes;
- empty, loading and error states;
- compact and large phone widths where relevant.

JVM screenshots do not verify system bars, real device rendering, touch
input, performance, TalkBack or OEM-specific behaviour. The owner
verifies the real APK on a device.

### Owner verification

Whenever appearance changes, provide fresh screenshots to the owner.
State which platform was rendered automatically and which was checked on
a real device or PC.

## 10. Project-specific exceptions

Document every deliberate deviation from this baseline in `Project.md`:

- the reason;
- the exact affected views or controls;
- the platform;
- whether the exception is temporary or permanent.

Do not let one-off exceptions create inconsistent styling elsewhere in
the application.
