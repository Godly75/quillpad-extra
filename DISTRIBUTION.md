# Distribution preparation

The chosen route is a public GitHub fork followed by an F-Droid submission. The application ID is `io.github.godly75.quillpadextra`, based on the connected GitHub account Godly75. The intended repository is https://github.com/Godly75/quillpad-extra.

The original GPL-3.0 license and attribution are retained. The app has a distinct name, application ID and launcher icon. The debug application uses an additional `.debug` suffix.

The upstream support and log-sending actions are hidden until the fork has its own contact details. Automatic crash reporting remains disabled.

## GitHub

The upstream workflows are guarded by `github.repository == 'quillpad/quillpad'`. A push to a branch named `quillpad-extra` does not match the existing push triggers for `master`, `dev-*` or `v*` tags. The guarded upstream jobs do not publish from a differently named fork. Recheck these conditions before any later push or workflow changes.

## F-Droid

F-Droid reviews source availability, licenses, dependencies and build reproducibility. Forks need a distinct application ID, name and icon. The English Fastlane description and changelog are prepared here. Existing localized store descriptions and screenshots come from upstream and need review before submission.

After publishing the source and a version tag, prepare an F-Droid metadata merge request or a Request for Packaging. Use the actual immutable commit or tag for the build recipe and verify the build in F-Droid tooling. No submission or release has been made yet.

`FDROID-METADATA.draft.yml` is a starting point for the separate fdroiddata repository. Its proposed tag does not exist until explicitly created and published. The local unsigned release build does not verify the F-Droid build server or guarantee acceptance.

See https://f-droid.org/docs/Inclusion_Policy/ for the current inclusion policy.
