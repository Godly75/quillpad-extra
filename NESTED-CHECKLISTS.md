# Nested checklists

Checklist notes support two levels of nested items.

## Editing

- Swipe right one quarter of the row width to indent a top-level item or outdent an already indented item. Use the item menu to add a second indentation level.
- Use the item options button to indent, outdent, change color, format Markdown or delete.
- Converting text to a checklist recognizes numbered markers such as `1.`, `1.1.` and `1.1.1.`, including indentation with spaces or tabs. Numbered items entered in a checklist are recognized when editing ends.
- Markdown formatting follows the note's Markdown setting. Tap an item to edit it. The top toolbar provides undo and redo for checklist changes.
- Drag the separate handle vertically to move an item or its entire subtree. While dragging a top-level item, nested rows temporarily collapse into small bars and return after release. Groups move one neighboring row at a time after crossing its midpoint. Hold any dragged item or group near the top or bottom of the visible screen to scroll in that direction while keeping it under your finger.
- Swipe left to run the action selected in Settings > Left swipe action. The default outdents nested items and opens options for top-level items.
- Available left-swipe actions include showing options, toggling completion, outdenting, choosing a color, moving a block up, deleting and disabling the gesture.
- Long-press an item's options button to collapse or expand all nested groups. Collapsed groups use the same compact bars shown during dragging. A tap still opens the item menu.
- Checking or unchecking a parent also updates all of its nested items. Individual items can still be checked independently.
- Completed items appear in an expandable section in the editor.

## Storage

Markdown export uses four spaces per nesting level. Item colors are stored in HTML comments such as `<!-- quillpad-color:Blue -->` and restored when reading the checklist. Existing one-level and legacy JSON items remain readable.

Other Markdown clients may handle indentation and color comments differently. Verify a backup and sync round trip before relying on them for important notes.

## Local verification

Run `gradle :app:testDebugUnitTest` for hierarchy and persistence tests. For standalone ARM phone test builds, see PHONE-TEST-BUILDS.md. Device gesture behavior requires a phone test.
