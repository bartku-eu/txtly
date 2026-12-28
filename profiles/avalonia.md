# Avalonia Desktop Profile

## 1. Scope

Use this profile when `Project.md` selects Avalonia.

- Targets: Windows x64 (primary), Linux x64 (optional).
- UI: Avalonia 11.3.x on `net10.0`.
- Tests: xUnit.
- UI verification: Avalonia.Headless with Skia rendering.

Do not use this profile for Android. Android projects use the MAUI or
Kotlin profile.

## 2. Prerequisites

| Tool | Check |
|---|---|
| .NET SDK 10 | `dotnet --version` |
| Avalonia packages | restored by NuGet |
| `zip` | `zip -v` (RTM archives) |
| Windows runtime | owner PC, for real execution |

Avalonia templates are not required; projects may reference the packages
directly.

## 3. Restore, build and test

```bash
dotnet restore
dotnet build -c Release
dotnet test -c Release
```

Use a solution file if the repository has one. Keep warnings visible; do
not suppress them globally to make a build pass.

## 4. Build ID injection

Allocate the ID first:

```bash
BUILD_ID="$(python3 tools/allocate_build_id.py)"
PHASE="Alpha"
```

Pass the values to MSBuild:

```bash
dotnet build -c Release \
  /p:BuildId="$BUILD_ID" \
  /p:Phase="$PHASE"
```

Recommended project wiring:

- `AssemblyVersion` and `FileVersion` stay valid numeric values.
- `InformationalVersion` becomes `<Phase> Build <BuildId>` before RTM and
  `<Version> Build <BuildId>` at RTM.
- A generated `BuildInfo` class or a compiled constant exposes the same
  values to the About screen.

Do not put the nine-digit Build ID into `AssemblyVersion` or
`FileVersion`.

## 5. UI screenshots

Keep a dedicated test or tool project, for example
`tests/ApplicationName.UiTests`.

Requirements:

- reference `Avalonia.Headless` and the Skia renderer;
- render the real application views, not mock controls;
- capture Light and Dark themes;
- capture compact layouts where the app supports them;
- write screenshots to a temporary or `artifacts/` folder that is not
  committed.

Run on Linux without a display. Inspect the output for clipping, spacing,
typography, theme and control-state defects.

Headless screenshots do not verify native window chrome, compositor
effects, GPU rendering, real DPI or real input.

## 6. Windows publish

### Alpha and Beta

Framework-dependent folder:

```bash
dotnet publish src/ApplicationName/ApplicationName.csproj \
  -c Release -r win-x64 --self-contained false \
  -o "Releases/ApplicationName-Alpha-$BUILD_ID/windows-x64"
```

For a single-target milestone, omit the `windows-x64/` subfolder and
publish to the package root.

Verify:

- `ApplicationName.exe` exists;
- `.dll`, `.deps.json`, `.runtimeconfig.json` and native libraries are
  present;
- content assets and localization folders are present;
- the package is framework-dependent;
- the required .NET Desktop Runtime is stated.

### RC

Produce both variants:

```bash
# framework-dependent
dotnet publish ... -r win-x64 --self-contained false -o .../windows-x64-fd

# self-contained
dotnet publish ... -r win-x64 --self-contained true -o .../windows-x64-sc
```

### RTM

Self-contained portable output:

```bash
dotnet publish src/ApplicationName/ApplicationName.csproj \
  -c Release -r win-x64 --self-contained true \
  -o "Releases/ApplicationName-1.0.0/windows-x64"
```

Create the ZIP with `zip -r`. The Windows installer is a separate
deliverable; see `Release.md` and `Environment.md`.

Cross-publishing `win-x64` works on Linux. Running and installer
verification require Windows.

## 7. Linux publish (optional)

```bash
dotnet publish src/ApplicationName/ApplicationName.csproj \
  -c Release -r linux-x64 --self-contained true \
  -o "Releases/ApplicationName-Alpha-$BUILD_ID/linux-x64"

tar -C "Releases/ApplicationName-Alpha-$BUILD_ID" \
  -czf "Releases/ApplicationName-Alpha-$BUILD_ID/ApplicationName-linux-x64.tar.gz" \
  linux-x64
```

Keep runtime files beside the executable. Do not move DLLs unless a
tested publish configuration supports it.

## 8. Localization

- Use `.resx` resources with Polish and English cultures.
- Verify that the generated satellite assemblies (`pl/`, `en/`) exist in
  the publish output.
- Test language switching at runtime.
- Do not hard-code user-facing strings in views or view models.

## 9. Common pitfalls

- Missing runtime pack for a cross-published RID; restore with the target
  RID before publishing.
- Native Avalonia libraries placed in the wrong folder.
- Paths resolved from the current working directory instead of the
  application root; test from a different working directory.
- Content assets not marked as copied to the output.
- Localization satellite assemblies missing from the package.
- Hard-coded DPI or pixel sizes.
- Treating a successful Linux build as Windows verification.

## 10. Verification handoff

Agent:

1. builds and tests;
2. runs the headless screenshot suite;
3. publishes the Windows package;
4. reports the exact path and runtime prerequisite;
5. marks it `built on linux, not executed on windows`.

Owner:

1. runs the `.exe` on Windows;
2. checks startup, main screens, theme, language and one representative
   workflow;
3. reports a short result in chat.

The agent records the owner's confirmation and does not claim Windows
verification before it.
