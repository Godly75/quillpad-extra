# Nested checklists

The local customization adds one level of subitems to checklist notes.

## Editing

- Swipe an item towards the end of the row to indent it. In a left-to-right layout, swipe right.
- Swipe a subitem towards the start to make it a top-level item. Swiping a top-level item towards the start deletes it.
- Tap the drag handle to open the item menu for indent, outdent or deletion. Drag the handle vertically to reorder.
- A top-level item with children cannot be indented. Moving a top-level item moves its children with it. Subitems can be reordered within their group.
- Removing a parent promotes its remaining children to top-level items. Outdenting a subitem places it after its remaining siblings.

The editor and note preview show indentation. Markdown export stores subitems with four leading spaces. Existing saved tasks default to top-level items.

Automatic movement of checked items is skipped for lists containing subitems to preserve their grouping. Synchronization with other clients depends on those clients preserving Markdown indentation. Verify a backup and sync round trip before using important notes.

## Local verification

Run `gradlew.bat testDebugUnitTest assembleDebug` with JDK 21 and Android SDK Platform 37.0 installed. The debug application ID has the suffix `.debug` so it can be installed alongside the original app and the fork release. No release signing or publication is configured by this change.
