# Quillpad extra

Quillpad extra is an independent open-source Android fork of [Quillpad](https://github.com/quillpad/quillpad), which is based on Quillnote. It adds nested checklist items while retaining the existing Markdown notes, reminders, attachments and synchronization features.

## Nested checklists

Swipe right to indent up to two levels. Configure the left-swipe action in Settings. Use the options button for colors and Markdown formatting, and drag the handle to move a block. See [the feature guide](NESTED-CHECKLISTS.md) for details.

## Build locally

Use JDK 21 and Android SDK Platform 37.0. On Windows run `gradlew.bat testDebugUnitTest assembleDebug`. The debug build has a separate application ID and can coexist with upstream Quillpad.

## Distribution

The intended route is a public GitHub fork followed by an F-Droid submission. See [distribution preparation](DISTRIBUTION.md) for the current status. No F-Droid listing or release is implied by this source tree.

## License and attribution

This project retains the upstream GNU General Public License version 3 and the original copyright notices. See [LICENSE](LICENSE) and [upstream Quillpad](https://github.com/quillpad/quillpad) for contributors and history.
