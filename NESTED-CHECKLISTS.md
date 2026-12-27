# Nested checklists

Checklist notes support two levels of nested items.

## Editing

- Swipe right about 40 percent of the row width to indent an item by one level.
- Use the item options button to indent, outdent, change color, format Markdown or delete.
- Converting text to a checklist recognizes numbered markers such as `1.`, `1.1.` and `1.1.1.`, including indentation with spaces or tabs. Numbered items entered in a checklist are recognized when editing ends.
- Markdown formatting follows the note's Markdown setting. Tap an item to edit it. The top toolbar provides undo and redo for checklist changes.
- Drag the separate handle vertically to move an item or its entire subtree.
- Swipe left to run the action selected in Settings > Left swipe action. The default outdents nested items and opens options for top-level items.
- Available left-swipe actions include showing options, toggling completion, outdenting, choosing a color, moving a block up, deleting and disabling the gesture.
- Checked items stay in their row by default. The existing Move checked items setting can enable automatic movement for lists without nesting.

## Storage

Markdown export uses four spaces per nesting level. Item colors are stored in HTML comments such as `<!-- quillpad-color:Blue -->` and restored when reading the checklist. Existing one-level and legacy JSON items remain readable.

Other Markdown clients may handle indentation and color comments differently. Verify a backup and sync round trip before relying on them for important notes.

## Local verification

Run `gradle :app:testDebugUnitTest` for hierarchy and persistence tests. For standalone ARM phone test builds, see PHONE-TEST-BUILDS.md. Device gesture behavior requires a phone test.
