# Quillpad extra

Quillpad extra is an independent open-source Android fork of [Quillpad](https://github.com/quillpad/quillpad), which is based on Quillnote. It adds nested checklist items while retaining the existing Markdown notes, reminders, attachments and synchronization features.

## Nested checklists

Swipe an item towards the end of the row to indent it. Swipe a subitem towards the start to outdent it. Tap the drag handle for the item menu or drag it vertically to reorder. See [the feature guide](NESTED-CHECKLISTS.md) for behavior and limitations.

## Build locally

Use JDK 21 and Android SDK Platform 37.0. On Windows run `gradlew.bat testDebugUnitTest assembleDebug`. The debug build has a separate application ID and can coexist with upstream Quillpad.

## Distribution

The intended route is a public GitHub fork followed by an F-Droid submission. See [distribution preparation](DISTRIBUTION.md) for the current status. No F-Droid listing or release is implied by this source tree.

## License and attribution

This project retains the upstream GNU General Public License version 3 and the original copyright notices. See [LICENSE](LICENSE) and [upstream Quillpad](https://github.com/quillpad/quillpad) for contributors and history.
