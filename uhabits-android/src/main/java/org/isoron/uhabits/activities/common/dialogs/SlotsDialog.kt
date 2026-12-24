package org.isoron.uhabits.activities.common.dialogs

import android.content.Context
import androidx.appcompat.app.AlertDialog
import org.isoron.platform.io.query
import org.isoron.platform.io.run
import org.isoron.platform.time.LocalDate
import org.isoron.uhabits.HabitsApplication
import org.isoron.uhabits.core.models.Habit
import org.isoron.uhabits.core.ui.callbacks.NumberPickerCallback

fun showSlotsDialog(
    context: Context,
    habit: Habit,
    date: LocalDate,
    notes: String,
    callback: NumberPickerCallback
) {
    val db = HabitsApplication.component.db
    val key = habit.uuid ?: return
    val names = habit.slotNames
    val day = date.daysSince2000
    var mask = 0
    val week = IntArray(names.size)
    db.query(
        "select date, mask from slot_checks where habit = ? and date between ? and ?",
        key,
        (day - 6).toString(),
        day.toString()
    ) { stmt ->
        val m = stmt.getInt(1)
        if (stmt.getInt(0) == day) mask = m
        for (i in names.indices) if (m and (1 shl i) != 0) week[i]++
    }
    val checked = BooleanArray(names.size) { mask and (1 shl it) != 0 }
    val labels = Array<CharSequence>(names.size) { "${names[it]}  (${week[it]}/7)" }
    AlertDialog.Builder(context)
        .setTitle(habit.name)
        .setMultiChoiceItems(labels, checked) { _, i, value -> checked[i] = value }
        .setPositiveButton(android.R.string.ok) { _, _ ->
            var newMask = 0
            for (i in names.indices) if (checked[i]) newMask = newMask or (1 shl i)
            db.run("insert or replace into slot_checks(habit, date, mask) values (?, ?, ?)") {
                bindText(1, key)
                bindInt(2, day)
                bindInt(3, newMask)
            }
            callback.onNumberPicked(checked.count { it }.toDouble(), notes)
        }
        .setNegativeButton(android.R.string.cancel, null)
        .show()
}
