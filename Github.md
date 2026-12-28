# Github.md — Repository, Checkpoint and Publication Rules

## 1. Repository ownership and visibility

- Every application has its own GitHub repository.
- The repository must remain **private** unless the owner explicitly
  instructs otherwise.
- Never make a repository public, change visibility, transfer ownership
  or alter access permissions without explicit approval.
- If the project has no remote repository, first complete the project
  analysis and the staged plan. Then tell the owner that no repository
  exists and ask whether the agent should create a new private
  repository.
- Do not create a repository, change remotes or publish source code
  without that approval.

## 2. Repository presentation by release phase

### Initial setup

The landing page should use the supplied logo and name, followed by a
short, factual description of what the application does. Do not invent
branding, links or claims.

### Pre-Alpha, Alpha and Beta

Keep the presentation minimal:

- logo and application name;
- concise purpose/description;
- essential development or test notes only when useful.

Do not spend time on extensive marketing copy or polished end-user
documentation while the product is changing substantially.

### RC

The product identity and layout should be mostly settled. Improve the
README to reflect the actual product, add concise usage and prerequisite
information, and prepare the final documentation structure. Do not
describe unfinished features as complete.

### RTM

Prepare the final repository presentation, subject to owner approval:

- polished README with logo, name, purpose, actual features and
  screenshots where useful;
- user and technical documentation appropriate to the product;
- source code and build instructions;
- accurate prerequisites and supported-platform information;
- release notes and known issues;
- downloadable release assets for the approved RTM packages.

Do not select an application licence or publish legal or marketing
material without asking the owner.

## 3. Private repository and downloads

The repository remains private by default. GitHub Releases and their
assets belong to that private repository and are available only to people
with the necessary access. Do not describe private-repository downloads
as publicly accessible.

If the owner wants downloads available to everyone, explain that this
requires an explicitly approved publication/access decision. Never make
the repository public as a workaround.

## 4. Branching and local work

- Inspect the current branch, remotes and `git status` before making
  changes.
- Preserve existing branches and remote work.
- Use the repository's established branch strategy if one exists.
- If none exists, use a simple, predictable strategy and document it in
  the plan.
- Keep incremental work local while a stage is in progress.
- Do not push every small fix, experiment or incomplete change.
- Do not force-push, rewrite shared history, delete remote branches or
  overwrite remote work without explicit approval.

## 5. Checkpoint-group backup

A build is not automatically a commit. Create a coherent checkpoint
after a meaningful group of changes:

- a feature or module reaches a stable working state;
- a substantial refactor is complete and tested;
- a related group of defects is fixed and verified;
- a risky change is about to begin and the current state is worth
  preserving.

Do not commit after every small edit or every build. Do not wait so long
that unrelated work accumulates.

Checkpoint sequence:

1. Inspect `git status` and the complete diff.
2. Exclude generated output, secrets, signing keys, local configuration
   and user data.
3. Include `build-state.json` with the latest allocated counter.
4. Create one coherent commit with a meaningful message.
5. Push to the project's private remote.
6. Verify the push result.
7. Report the commit identifier and remote branch.

Ordinary checkpoints do not update the repository landing page,
screenshots or GitHub Releases.

## 6. Stage acceptance and push

The required sequence for a formal stage is:

1. Implement the approved stage locally.
2. Build and test it; inspect the automated UI screenshots.
3. Prepare the local package when required by `Release.md`.
4. Present the completed stage and wait for the owner's explicit
   acceptance.
5. Record the owner's real-platform verification, if provided.
6. Inspect `git status` and review the complete diff.
7. Ensure secrets, local user data, generated build files and unintended
   release output are excluded.
8. Create a coherent commit for the accepted stage.
9. Push the commit to the private repository.
10. Verify the push and report the commit identifier and branch.
11. Only after successful push verification may the agent begin the next
    stage.

If the owner requests changes after reviewing the stage, make those
changes, rerun affected checks and present the revised result. Do not
commit or push the stage as accepted until the owner accepts it.

If commit or push fails, report the exact issue and leave the work
intact. Do not claim publication succeeded.

## 7. Commit quality

- Use meaningful commit messages describing the completed stage or
  coherent change.
- Keep commits focused and reviewable.
- Do not include secrets, local configuration, temporary screenshots,
  build output or signing material.
- Do not amend or rewrite already-pushed commits unless the owner
  explicitly authorises it.
- Do not use a commit to hide unrelated changes.
- Do not commit `local.properties`, `keystore.properties`, `*.jks`,
  `*.keystore`, `google-services.json` or any file containing tokens.

## 8. Tags and GitHub Releases

- Do not create GitHub Releases or upload binaries automatically at every
  stage.
- Local stage packages are governed by `Release.md`; they are not GitHub
  Releases.
- Use tags to identify accepted milestones:
  - `alpha-<BuildID>`, `beta-<BuildID>`, `rc-<BuildID>`;
  - `v<Major.Minor.Patch>` for an approved RTM.
- Keep tags consistent with the version and package folder in the
  application.
- Do not invent a tag that conflicts with the actual version.
- Create and publish the final RTM GitHub Release only after the owner
  explicitly approves publication.
- Attach only the approved deployment packages and release notes.
- Verify the release page and assets after publication.

Android notes:

- Attach the APK; attach the AAB only when the owner requests store
  distribution.
- Never attach an unsigned APK as the primary RTM artifact.
- Do not upload a keystore or signing password.

Windows and Linux notes:

- Attach the selected installer and portable ZIP or archive.
- Do not claim a platform is supported unless the corresponding artifact
  was built and verified.

## 9. README and assets

Use the same general README structure across applications, adapted to the
actual product:

1. Logo and application name.
2. One- or two-sentence purpose.
3. Current phase/status and Build ID when useful.
4. Brief feature overview appropriate to the phase.
5. Screenshots or usage information at RC/RTM where available.
6. Installation/prerequisites and downloads at RTM.
7. Documentation and support/creator links only when real destinations
   are supplied.

Use supplied logo assets. Do not generate or substitute a new logo
without a project requirement or owner approval.

## 10. Safety checklist before every push

- [ ] Owner accepted the stage.
- [ ] Owner's real-platform result recorded, if provided.
- [ ] `git status` inspected.
- [ ] Diff reviewed.
- [ ] Correct branch and remote confirmed.
- [ ] No secrets, tokens, keystores or signing passwords included.
- [ ] No unintended `bin`, `obj`, `app/build`, `.gradle`, cache, user data
      or release output included.
- [ ] `build-state.json` included when it changed.
- [ ] Relevant build/tests completed and reported.
- [ ] Commit message accurately describes the stage.
- [ ] Push result verified.

## 11. Safety checklist before RTM publication

- [ ] Owner explicitly approved RTM publication.
- [ ] Repository is still private unless the owner explicitly directed
      otherwise.
- [ ] Final README and documentation describe the actual application.
- [ ] Version and release notes are correct.
- [ ] All intended packages were tested to the extent reported.
- [ ] Android APK is release-signed; AAB included only if requested.
- [ ] Windows and Linux artifacts match the selected RTM scope.
- [ ] No secrets, private data or unintended files are attached.
- [ ] GitHub Release and downloadable assets were verified after
      publication.
