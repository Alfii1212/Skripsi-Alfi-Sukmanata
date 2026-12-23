package com.yuch.aturdana.guide

import android.text.InputType
import android.view.inputmethod.EditorInfo
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import com.google.android.material.checkbox.MaterialCheckBox
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.yuch.aturdana.R
import com.yuch.aturdana.view.MoneyEditText

internal class PracticeForm(private val root: LinearLayout, private val session: PracticeSession) {
    private val fields = linkedMapOf<PracticeField, EditText>()
    private val layouts = linkedMapOf<PracticeField, TextInputLayout>()
    private var review: MaterialCheckBox? = null
    private val context get() = root.context
    private val gap get() = (16 * root.resources.displayMetrics.density).toInt()

    init {
        root.removeAllViews()
        if (session.stage != PracticeStage.COMPLETE && session.stage != PracticeStage.SCHEDULED) {
            when (session.lesson) {
                PracticeLesson.RECORD, PracticeLesson.RECURRING -> {
                    money(PracticeField.AMOUNT, R.id.guide_amount, R.string.guide_nominal, session.input.amount)
                    dropdown(PracticeField.TYPE, R.id.guide_type, R.string.guide_type, listOf("Pendapatan", "Pengeluaran"), session.input.type)
                    dropdown(PracticeField.CATEGORY, R.id.guide_category, R.string.guide_category, listOf("Makan", "Transportasi", "Internet", "Gaji"), session.input.category)
                    text(PracticeField.NOTE, R.id.guide_note, R.string.guide_note, session.input.note)
                    if (session.lesson == PracticeLesson.RECURRING) dropdown(PracticeField.REPEAT, R.id.guide_repeat,
                        R.string.guide_repeat, listOf("Sekali saja", "Mingguan", "Bulanan"), repeatLabel(session.input.repeat))
                }
                PracticeLesson.EDIT -> money(PracticeField.AMOUNT, R.id.guide_amount, R.string.guide_nominal, session.input.amount)
                PracticeLesson.SCAN -> if (session.stage == PracticeStage.REVIEW) {
                    money(PracticeField.AMOUNT, R.id.guide_amount, R.string.guide_nominal, session.input.amount)
                    dropdown(PracticeField.TYPE, R.id.guide_type, R.string.guide_type, listOf("Pendapatan", "Pengeluaran"), session.input.type)
                    dropdown(PracticeField.CATEGORY, R.id.guide_category, R.string.guide_category, listOf("Makan", "Transportasi", "Internet"), session.input.category)
                    text(PracticeField.NOTE, R.id.guide_note, R.string.guide_note, session.input.note)
                    review = MaterialCheckBox(context).apply {
                        id = R.id.guide_review
                        setText(R.string.scan_review)
                        isChecked = session.input.reviewed
                        isSaveEnabled = false
                    }.also(root::addView)
                }
                PracticeLesson.FILTER -> {
                    text(PracticeField.QUERY, R.id.guide_query, R.string.guide_query, session.input.query)
                    dropdown(PracticeField.CATEGORY, R.id.guide_category, R.string.guide_category,
                        listOf(context.getString(R.string.guide_all_categories), "Makan", "Internet"), session.input.category)
                    dropdown(PracticeField.SOURCE, R.id.guide_source, R.string.guide_source,
                        listOf(context.getString(R.string.guide_all_sources), "Manual", "Scan"), sourceLabel(session.input.source))
                    money(PracticeField.MINIMUM, R.id.guide_minimum, R.string.guide_minimum, session.input.minimum)
                    money(PracticeField.MAXIMUM, R.id.guide_maximum, R.string.guide_maximum, session.input.maximum)
                }
                PracticeLesson.BUDGET -> if (session.stage == PracticeStage.REVIEW) {
                    money(PracticeField.AMOUNT, R.id.guide_amount, R.string.guide_food_budget, session.input.amount)
                    money(PracticeField.TRANSPORT, R.id.guide_transport, R.string.guide_transport_budget, session.input.transport)
                }
            }
        }
    }

    fun read(): PracticeInput {
        val old = session.input
        fun value(field: PracticeField, fallback: String) = fields[field]?.text?.toString() ?: fallback
        fun amount(field: PracticeField, fallback: Double?): Double? = if (field !in fields) fallback else
            (fields[field] as MoneyEditText).let { if (it.text.isNullOrBlank()) null else it.getCleanDoubleValue().toDouble() }
        return old.copy(amount = amount(PracticeField.AMOUNT, old.amount), type = value(PracticeField.TYPE, old.type),
            category = value(PracticeField.CATEGORY, old.category), note = value(PracticeField.NOTE, old.note),
            query = value(PracticeField.QUERY, old.query), minimum = amount(PracticeField.MINIMUM, old.minimum),
            maximum = amount(PracticeField.MAXIMUM, old.maximum), transport = amount(PracticeField.TRANSPORT, old.transport),
            source = when (value(PracticeField.SOURCE, sourceLabel(old.source))) { "Manual" -> "manual"; "Scan" -> "scan"; else -> "" },
            repeat = when (value(PracticeField.REPEAT, repeatLabel(old.repeat))) { "Sekali saja" -> "none"; "Mingguan" -> "weekly"; "Bulanan" -> "monthly"; else -> "" },
            reviewed = review?.isChecked ?: old.reviewed)
    }

    fun showError(field: PracticeField?, message: String) {
        layouts.values.forEach { it.error = null }
        if (field != null) {
            layouts[field]?.error = message
            fields[field]?.requestFocus()
        } else review?.requestFocus()
    }

    private fun money(field: PracticeField, id: Int, label: Int, value: Double?) {
        val layout = layout(label)
        val input = MoneyEditText(layout.context).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            if (value != null) setMoneyValue(value)
        }
        add(field, id, layout, input)
    }

    private fun text(field: PracticeField, id: Int, label: Int, value: String) {
        val layout = layout(label)
        val input = TextInputEditText(layout.context).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            setText(value)
        }
        add(field, id, layout, input)
    }

    private fun dropdown(field: PracticeField, id: Int, label: Int, choices: List<String>, value: String) {
        val layout = layout(label, dropdown = true)
        val input = MaterialAutoCompleteTextView(layout.context).apply {
            inputType = InputType.TYPE_NULL
            val inset = resources.getDimensionPixelSize(R.dimen.space_4)
            setPaddingRelative(inset, inset, inset, inset)
            setAdapter(ArrayAdapter(context, R.layout.item_dropdown_category, choices))
            setDropDownBackgroundResource(R.drawable.bg_dropdown_menu)
            setText(value, false)
        }
        add(field, id, layout, input)
    }

    private fun layout(label: Int, dropdown: Boolean = false) = TextInputLayout(context).apply {
        hint = context.getString(label)
        boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
        if (dropdown) endIconMode = TextInputLayout.END_ICON_DROPDOWN_MENU
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = gap }
    }

    private fun add(field: PracticeField, id: Int, layout: TextInputLayout, input: EditText) {
        input.id = id
        input.isSaveEnabled = false
        input.imeOptions = EditorInfo.IME_ACTION_DONE
        input.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 16f)
        input.setTextColor(ContextCompat.getColor(context, R.color.text_primary))
        input.minHeight = (56 * root.resources.displayMetrics.density).toInt()
        layout.addView(input, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        root.addView(layout)
        fields[field] = input
        layouts[field] = layout
    }

    private fun repeatLabel(value: String) = when (value) { "none" -> "Sekali saja"; "weekly" -> "Mingguan"; "monthly" -> "Bulanan"; else -> "" }
    private fun sourceLabel(value: String) = when (value) { "manual" -> "Manual"; "scan" -> "Scan"; else -> "" }
}
