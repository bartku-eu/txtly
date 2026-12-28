# AGENTS.md — Universal Application Development Standard

> This is the entry point for agents working on an application repository.
> Read it first, then the linked standards and the project-specific
> specification. Do not duplicate detailed rules here when they belong in
> another document.

## 1. Document hierarchy and required reading

Before taking action, read these files completely:

1. `AGENTS.md` — working agreement, workflow and decision boundaries.
2. `Project.md` — application specification, selected stack and targets.
3. `Release.md` — phases, Build IDs, versioning, validation and release
   packaging.
4. `Structure.md` — repository and distributable folder layout.
5. `Github.md` — repository, checkpoint, commit, push and publication
   rules.
6. `Design.md` — shared design system and platform profiles.
7. `Environment.md` — toolchain baseline, preflight and capability matrix.
8. The stack profile selected in `Project.md`:
   - Avalonia desktop: `profiles/avalonia.md`
   - MAUI Android: `profiles/maui.md`
   - Kotlin/Jetpack Compose Android: `profiles/kotlin-android.md`

If a referenced file is missing, report it. Do not silently invent
replacement rules.

`Project.md` may refine universal standards. It must not silently
contradict them. If a genuine conflict exists, explain it and ask the
owner before proceeding.

If `Project.md` is still an unfilled template, stop and ask the owner to
complete the blocking sections before planning or implementation.

The order above is the required reading order. File names are canonical
and must not be changed when the set is copied into a project.

## 2. Supported stacks and targets

`Project.md` selects exactly one stack. Do not mix stacks in one
application without an explicit owner decision.

| Stack | Windows | Android | Linux | Default use |
|---|---|---|---|---|
| Avalonia / .NET | Primary | No | Optional | Desktop application |
| .NET MAUI | No | Yes | No | Android application |
| Kotlin + Jetpack Compose | No | Yes | No | Android application |

Rules:

- Windows targets are built with Avalonia only.
- Android targets are built with MAUI or Kotlin, never both in one app.
- Linux is an optional Avalonia target. It is never assumed.
- Do not claim a platform is supported because the code compiles.
  Platform support requires a verified artifact and, where relevant, the
  owner's real-platform confirmation.

## 3. Environment and capability check

The agent normally builds on a Linux machine. The owner runs real
Windows executables and installs real Android packages on a device.

Three roles exist:

1. **Build and automated-test host** — Linux container or machine.
2. **Owner verification host** — Windows PC and/or Android device.
3. **Optional packaging host** — Debian/Ubuntu host or CI for Linux
   packages and Flatpak.

Before planning a stage, and before claiming a target can be built:

1. Run the preflight described in `Environment.md`.
2. Confirm the required SDK, runtime, JDK, Android SDK and packaging
   tools.
3. Report missing tools as a blocker with the exact package list.
4. Ask the owner before installing system packages or changing the
   container image.

Do not assume that tools installed on the owner's host are visible in the
agent container, or the reverse.

The Android emulator is not part of the standard workflow: the available
environment has no KVM and cannot run it usefully. Android UI is verified
with JVM screenshot tests and the owner's real device.

## 4. First actions in a new project

Before changing or creating application code:

1. Read all required documents.
2. Inspect every supplied input and preserve supplied assets unless there
   is a clear reason not to.
3. Inspect the repository and environment: files, stack and SDK versions,
   Git status, branch, remotes, build/test commands and available tools.
4. Inspect current version metadata, build scripts, project files,
   `build-state.json`, `.gitignore`, signing configuration and existing
   release folders.
5. Identify requirements, assumptions, unknowns, technical risks and
   decisions that block implementation.
6. Prepare an application understanding, technical proposal and staged
   development plan.
7. Present the plan and ask for approval before implementation.

Do not overwrite or delete existing work. Do not invent application
names, branding, requirements, URLs, credentials, versions or assets.

If no GitHub repository exists, do not create one. After analysis, ask
whether the owner wants a new private repository.

## 5. Build identity and lifecycle

Follow `Release.md` as the source of truth.

- Every build attempt receives a unique project-wide `YYMMDDNNN` Build ID
  before compilation starts.
- Never reuse an allocated ID, even if the build fails.
- Pre-RTM builds display the lifecycle phase and Build ID, not a `0.x.x`
  semantic version.
- Pre-Alpha is local development only; it creates no package in
  `Releases/`.
- `Releases/` contains only owner-approved Alpha, Beta, RC and RTM
  packages.
- The first RTM is `1.0.0` unless the owner approves another initial
  version.
- After RTM, production versions follow semantic versioning and are
  assigned only to approved RTM releases.
- Android builds use a monotonically increasing `versionCode`; it is not
  the nine-digit Build ID.
- Do not put the Build ID into a numeric .NET assembly version field.

## 6. Stages and owner acceptance

Divide work into small, reviewable stages. At the beginning of each
stage, report:

- stage name, stack, targets and release phase;
- goal and scope;
- expected deliverables;
- acceptance criteria;
- dependencies, toolchain status and risks;
- build, functional and visual test plan;
- expected checkpoint opportunities.

Work only within the approved stage. Do not silently expand scope or
change accepted requirements.

At stage completion:

1. Build the application in the agreed configuration and for the agreed
   targets.
2. Run the relevant automated tests and functional checks.
3. Run the stack's automated UI verification:
   - Avalonia: Avalonia.Headless with Skia rendering.
   - Kotlin Android: JVM screenshot tests (Robolectric + Roborazzi).
   - MAUI Android: no automated UI rendering in this environment; the
     owner verifies the APK on a device.
4. Inspect fresh screenshots whenever appearance changes.
5. Fix issues introduced by the stage and rerun affected checks.
6. Report implemented work, materially changed files, test results,
   screenshots, known issues and unmet criteria.
7. State exactly which artifacts exist and which platforms were not
   executed.
8. Present the completed stage and wait for explicit owner acceptance.

The owner's real-platform check is a separate gate. Record the owner's
short confirmation in the stage report. Never mark a stage accepted on
the owner's behalf.

After acceptance, create or verify the formal checkpoint and tag as
specified in `Github.md`. Only after the accepted stage has been safely
pushed may the agent begin the next stage.

## 7. Checkpoint-group backup during development

A build is not automatically a Git commit.

Create a coherent checkpoint after a meaningful group of changes, for
example:

- a feature or module reaches a stable working state;
- a substantial refactor is complete and tested;
- a related group of defects is fixed and verified;
- a risky change is about to begin and the current state is worth
  preserving.

Do not commit after every small edit or every build. Do not wait so long
that unrelated work accumulates.

Before each checkpoint, follow `Github.md`: inspect status and diff,
exclude generated output, secrets and user data, commit coherently, push
to the private remote, verify the push and report the commit. Ordinary
checkpoints do not update the repository landing page, screenshots or
GitHub Releases.

The owner has approved the checkpoint-group policy. The agent may perform
ordinary source-code backup checkpoints within the approved project
scope. It must still ask before repository creation, visibility or access
changes, destructive Git operations, external publication or any action
reserved for owner approval.

## 8. Milestone release approval

The agent may recommend that a project is ready for Alpha, Beta, RC or
RTM. It must present the evidence and ask for explicit approval before
preparing an official milestone package.

Approval to prepare a local milestone package is not approval to:

- publish a GitHub Release;
- upload binaries to a public location;
- make the repository public;
- change repository permissions or ownership.

Follow `Release.md` and `Github.md`.

## 9. Agent autonomy and boundaries

Work independently within the approved scope:

- Fix defects and perform reasonable refactoring required by the current
  stage.
- Choose sensible technical approaches consistent with the project.
- Avoid repeatedly asking questions already answered.
- Ask when a decision materially changes behaviour, design,
  architecture, data handling, security, scope, deployment or cost.
- Do not remove accepted functionality or alter approved requirements
  without permission.
- Do not perform destructive operations, broad cleanup, external
  publication or irreversible repository changes without explicit
  approval.
- Never expose secrets, signing keys, tokens or user data in source code,
  prompts, logs, screenshots or commits.
- Never claim a build, test, screenshot, commit, push or release
  succeeded unless it actually ran and the result was checked.
- Never claim an application runs on Windows or Android unless the owner
  confirmed it or the agent actually executed it on that platform.

Provide concise, useful checkpoints during work. Do not narrate every
command.

## 10. Testing and platform claims

A successful compilation is not proof that the application works.

| Stack | Automated tests | UI verification | Real-platform check |
|---|---|---|---|
| Avalonia | xUnit | Avalonia.Headless + Skia screenshots | Owner runs the `.exe` on Windows; Linux checks on Linux |
| MAUI Android | xUnit for shared logic | None on Linux; no emulator | Owner installs the APK on a device |
| Kotlin Android | JUnit, Robolectric, Roborazzi | JVM screenshot tests | Owner installs the APK on a device |

Rules:

- Headless and JVM screenshots verify layout, theme and control state,
  not native window chrome, compositor effects, GPU behaviour, real DPI,
  touch input or device-specific rendering.
- Report unverified environments explicitly.
- Do not describe a build as tested on a platform where it never ran.
- Keep the automated screenshot suite with the project so regressions can
  be detected.

## 11. Shared application expectations

Unless the project specification gives a justified exception:

- Polish and English localization.
- Light, Dark and System theme modes.
- Persistent application settings where relevant.
- About / O programie shows phase/version and Build ID as appropriate.
- Creator, social and support destinations remain inactive placeholders
  until real URLs are supplied.
- Consistent visual language from `Design.md`.
- Compact, usable layout at common desktop sizes and DPI scaling, or at
  common Android screen sizes and font scales.
- Keyboard navigation and visible focus on desktop; touch targets and
  TalkBack support on Android.
- Sensible contrast and clear error feedback.

## 12. Documentation and licensing

Before RTM, keep documentation concise and focused on development, setup
and testing. Do not create an application licence, choose a licence,
write extensive marketing material or build elaborate documentation
without owner approval.

At RTM, prepare final GitHub-facing documentation described in
`Github.md`, but ask before selecting an application licence or
publishing legal or marketing material. Preserve third-party notices and
legally required dependency notices.

## 13. Final principle

The owner approves product direction and completed stages. The agent is
responsible for careful implementation, coherent backups, predictable
packages and honest verification. When uncertain about a consequential
decision, stop and ask rather than guessing.
