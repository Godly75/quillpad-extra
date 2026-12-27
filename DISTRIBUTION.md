# Distribution preparation

Quillpad Extra is hosted at [Godly75/quillpad-extra](https://github.com/Godly75/quillpad-extra). The development branch is `quillpad-extra`. The app uses the distinct Android application ID `io.github.godly75.quillpadextra`, a separate name and launcher icon. Debug builds add `.debug`.

The original GPL-3.0 license and attribution are retained. Automatic crash reporting remains disabled.

## GitHub

The upstream workflows are guarded by `github.repository == 'quillpad/quillpad'`. A push to `quillpad-extra` does not match the existing push triggers for `master`, `dev-*` or `v*` tags. Recheck these conditions before later pushes or workflow changes.

## F-Droid

No official submission or listing has been made. The [inclusion policy](https://f-droid.org/docs/Inclusion_Policy/) calls for meaningful unique functionality and normally at least six months of public development, with exceptions for demonstrated users, established F-Droid maintainers or event apps. The new fork has not established that history.

The [submission guide](https://f-droid.org/en/docs/Submitting_to_F-Droid_Quick_Start_Guide/) describes a GitLab fdroiddata merge request, source and license review, and an isolated build. A Request for Packaging is another route. The maintainers decide acceptance and publish their own builds.

`FDROID-METADATA.draft.yml` is a draft. Its version tag must be created and published before submission, and the recipe and dependencies must be checked with fdroidserver. The local Android build does not verify the F-Droid build. Review localized store descriptions and screenshots before submission.
