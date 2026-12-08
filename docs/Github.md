# Github.md — Txtly Repository, Checkpoints, Milestones and Publication

## 1. Repository ownership and visibility
- Every application has its own GitHub repository.
- The repository remains **private** unless the owner explicitly instructs otherwise.
- Never change visibility, transfer ownership or alter access permissions without explicit approval.
- Do not create repositories, change remotes or publish source without approval.

## 2. Three distinct GitHub activities
1. **Checkpoint backup** — coherent source commit/push during development.
2. **Milestone checkpoint** — commit/tag for an owner-approved Alpha/Beta/RC/RTM milestone.
3. **GitHub Release** — separately approved release page and assets, normally RTM.

A local package in `Releases/` is not automatically a GitHub Release.

## 3. Checkpoint policy
Create a checkpoint after a meaningful group of changes:
- a feature or module reaches a stable state;
- a substantial refactor is complete and tested;
- a related group of defects is fixed and verified;
- an important configuration/documentation change is complete;
- before a risky change.

Do not commit every tiny edit or every build. Do not let large unrelated work accumulate.

Checkpoint commits include source, assets, tests and project documentation. Exclude:
- `build/`, `app/build/`, `.gradle/`, `.kotlin/`;
- local configuration and secrets;
- APK/AAB release binaries;
- temporary screenshots.

Do not create a GitHub Release for an ordinary checkpoint.

## 4. Repository presentation
### Initial setup
Use the supplied logo and application name, followed by a short factual description.

### Alpha/Beta
Keep presentation minimal:
- logo and app name;
- concise purpose;
- essential build/test notes when useful.

Ordinary checkpoints do not require README changes.

### RC
Improve README to reflect the actual product, add usage/prerequisites and refresh screenshots when the UI changes materially.

### RTM
Prepare final README, documentation, build instructions, release notes and approved downloadable assets.

Do not choose a licence or publish legal/marketing material without the owner.

## 5. Stage acceptance and milestone checkpoint
1. Implement the approved stage locally.
2. Build and test.
3. Prepare a local package only for an approved milestone.
4. Present the completed stage and wait for explicit owner acceptance.
5. Inspect `git status` and review the diff.
6. Ensure secrets, local data and build output are excluded.
7. Create a coherent milestone commit.
8. Create/update an annotated tag:
   - Alpha/Beta/RC: phase and Build ID, e.g. `alpha-261208067`.
   - RTM: production version, e.g. `v1.0.0`.
9. Push the commit and tag to the private repository.
10. Verify the push and report commit ID, tag and remote branch.

If commit or push fails, report the exact issue and leave work intact. Do not claim publication succeeded.

## 6. Commit quality and safety
- Use meaningful commit messages.
- Keep commits focused and reviewable.
- Do not include secrets, local configuration or build output.
- Do not amend or rewrite pushed commits without approval.
- Do not force-push or delete remote branches without approval.
- Inspect branch, remote and status before pushing.
- Verify push results.

Suggested messages:
- `[BUILD 261208067] Complete settings and localization`
- `[ALPHA 261208067] Approved initial functional milestone`
- `[RTM 1.0.0] Initial production release`

## 7. Tags and GitHub Releases
- Do not create GitHub Releases or upload binaries automatically.
- Milestone tags identify approved source states; they are not GitHub Releases.
- Create/publish the final RTM GitHub Release only after explicit approval.
- Attach only approved packages and release notes.
- Verify the release page and assets after publication.
- The repository stays private unless separately approved.

## 8. README and screenshots
README structure:
1. Logo and application name.
2. One- or two-sentence purpose.
3. Current phase and Build ID before RTM, or production version after RTM.
4. Brief feature overview.
5. Screenshots/usage at RC/RTM where useful.
6. Installation/prerequisites and downloads at RTM.
7. Documentation and support links only when real.

Do not refresh screenshots for ordinary checkpoints. Use actual screenshots, not mock-ups presented as real.

## 9. Safety checklist before every checkpoint push
- [ ] Correct repository, branch and remote confirmed.
- [ ] `git status` inspected.
- [ ] Diff reviewed.
- [ ] No secrets or credentials included.
- [ ] No unintended build output or release binaries included.
- [ ] `build-state.json` is valid if changed.
- [ ] Relevant build/tests completed and reported.
- [ ] Commit message accurately describes the checkpoint.
- [ ] Push result verified.

## 10. Safety checklist before milestone push/tag
- [ ] Owner accepted the milestone.
- [ ] Package matches the accepted Build ID/version.
- [ ] Tests and screenshots completed/reported.
- [ ] Correct branch and remote confirmed.
- [ ] Diff reviewed; no secrets or generated output included.
- [ ] Correct milestone tag created.
- [ ] Push and tag verification completed.

## 11. Safety checklist before RTM GitHub Release publication
- [ ] Owner explicitly approved publication.
- [ ] Repository remains private unless separately directed.
- [ ] Final README and documentation describe the actual application.
- [ ] Version, Build ID and release notes are correct.
- [ ] Selected packages were tested to the extent reported.
- [ ] Assets match the approved platform/package scope.
- [ ] No secrets, private data or unintended files attached.
- [ ] Release page and assets verified after publication.
