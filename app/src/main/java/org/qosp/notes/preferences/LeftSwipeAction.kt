package org.qosp.notes.preferences

import me.msoul.datastore.EnumPreference
import me.msoul.datastore.key
import org.qosp.notes.R

enum class LeftSwipeAction(override val nameResource: Int) : HasNameResource, EnumPreference by key("task_left_swipe_action") {
    CONTEXTUAL(R.string.task_swipe_contextual) { override val isDefault = true },
    MENU(R.string.task_swipe_menu),
    TOGGLE(R.string.task_swipe_toggle),
    OUTDENT(R.string.task_outdent),
    COLOR(R.string.task_color),
    MOVE_UP(R.string.task_swipe_move_up),
    DELETE(R.string.task_delete),
    NONE(R.string.task_swipe_none),
}
