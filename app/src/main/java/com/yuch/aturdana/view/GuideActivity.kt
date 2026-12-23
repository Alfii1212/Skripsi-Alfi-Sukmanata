package com.yuch.aturdana.view

import android.content.Context
import android.os.Bundle
import android.view.View
import android.view.inputmethod.InputMethodManager
import androidx.activity.OnBackPressedCallback
import androidx.core.content.ContextCompat
import com.yuch.aturdana.R
import com.yuch.aturdana.databinding.ActivityGuideBinding
import com.yuch.aturdana.databinding.ItemGuideLessonBinding
import com.yuch.aturdana.guide.*
import com.yuch.aturdana.ui.MotionActivity
import com.yuch.aturdana.ui.MotionDialogBuilder

class GuideActivity : MotionActivity() {
    private lateinit var binding: ActivityGuideBinding
    private var session: PracticeSession? = null
    private var form: PracticeForm? = null
    private var hintVisible = false
    private var issue: PracticeProblem? = null
    private val progress by lazy { getSharedPreferences("guide_practice", Context.MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGuideBinding.inflate(layoutInflater)
        setContentView(binding.root)
        savedInstanceState?.getString("lesson")?.let { name ->
            val lesson = PracticeLesson.entries.firstOrNull { it.name == name } ?: return@let
            val stage = PracticeStage.entries.firstOrNull { it.name == savedInstanceState.getString("stage") } ?: PracticeStage.START
            session = PracticeSession(lesson, stage, savedInstanceState.getBundle("input")?.readInput() ?: PracticeSession.initialInput(lesson)).apply {
                filterApplied = savedInstanceState.getBoolean("filter_applied")
            }
            hintVisible = savedInstanceState.getBoolean("hint")
            issue = PracticeProblem.entries.firstOrNull { it.name == savedInstanceState.getString("issue") }
        }
        binding.btnBack.setOnClickListener { leaveLesson() }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() { leaveLesson() }
        })
        binding.practiceHelp.setOnClickListener {
            hintVisible = !hintVisible
            showHint()
        }
        binding.practiceAction.setOnClickListener { act() }
        binding.practiceOther.setOnClickListener { showMenu() }
        render(scrollTop = savedInstanceState == null)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        session?.let { exercise ->
            exercise.input = form?.read() ?: exercise.input
            outState.putString("lesson", exercise.lesson.name)
            outState.putString("stage", exercise.stage.name)
            outState.putBundle("input", exercise.input.toBundle())
            outState.putBoolean("filter_applied", exercise.filterApplied)
            outState.putBoolean("hint", hintVisible)
            outState.putString("issue", issue?.name)
        }
        super.onSaveInstanceState(outState)
    }

    private fun leaveLesson() {
        if (session != null) showMenu() else finish()
    }

    private fun showMenu() {
        hideKeyboard()
        session = null
        form = null
        hintVisible = false
        issue = null
        render()
    }

    private fun startLesson(lesson: PracticeLesson) {
        session = PracticeSession(lesson)
        hintVisible = false
        issue = null
        render()
    }

    private fun render(scrollTop: Boolean = true) {
        val exercise = session
        binding.guideMenu.visibility = if (exercise == null) View.VISIBLE else View.GONE
        binding.practicePanel.visibility = if (exercise == null) View.GONE else View.VISIBLE
        if (exercise == null) {
            renderMenu()
        } else {
            val content = content(exercise.lesson)
            binding.practiceTitle.setText(content.title)
            binding.practiceMission.setText(content.mission)
            binding.practiceHint.setText(content.hint)
            binding.practiceContext.text = contextText(exercise)
            form = PracticeForm(binding.practiceFields, exercise)
            val complete = exercise.stage == PracticeStage.COMPLETE
            binding.practiceHelp.visibility = if (complete) View.GONE else View.VISIBLE
            binding.practiceAction.setText(actionLabel(exercise))
            binding.practiceFeedback.visibility = if (complete || issue != null) View.VISIBLE else View.GONE
            binding.practiceFeedback.setTextColor(ContextCompat.getColor(this, if (complete) R.color.positive else R.color.warning_text))
            if (complete) binding.practiceFeedback.setText(R.string.guide_success)
            else issue?.let { binding.practiceFeedback.setText(problemLabel(it)) }
            showHint()
        }
        if (scrollTop) binding.guideScroll.post { binding.guideScroll.scrollTo(0, 0) }
    }

    private fun renderMenu() {
        val completed = completedLessons()
        binding.guideProgressText.text = getString(R.string.guide_progress, completed.size, PracticeLesson.entries.size)
        binding.guideProgress.max = PracticeLesson.entries.size
        binding.guideProgress.progress = completed.size
        binding.guideProgress.contentDescription = binding.guideProgressText.text
        binding.guideLessons.removeAllViews()
        PracticeLesson.entries.forEach { lesson ->
            val item = ItemGuideLessonBinding.inflate(layoutInflater, binding.guideLessons, false)
            val content = content(lesson)
            item.lessonStart.setText(content.title)
            item.lessonStart.setIconResource(content.icon)
            item.lessonStart.setOnClickListener { startLesson(lesson) }
            item.lessonDescription.setText(content.description)
            item.lessonStatus.setText(if (lesson.name in completed) R.string.guide_lesson_done else R.string.guide_lesson_ready)
            item.lessonStatus.setTextColor(ContextCompat.getColor(this, if (lesson.name in completed) R.color.positive else R.color.text_secondary))
            binding.guideLessons.addView(item.root)
        }
    }

    private fun act() {
        val exercise = session ?: return
        hideKeyboard()
        if (exercise.stage == PracticeStage.COMPLETE) { startLesson(exercise.lesson); return }
        exercise.input = form?.read() ?: exercise.input
        if (exercise.stage == PracticeStage.SCHEDULED) {
            MotionDialogBuilder(this).setTitle(R.string.guide_confirm_title).setMessage(R.string.guide_confirm_message)
                .setPositiveButton(R.string.guide_confirm_positive) { _, _ ->
                    if (exercise.confirmReminder()) { markCompleted(exercise); render() }
                }.setNegativeButton(R.string.guide_cancel, null).show()
            return
        }
        val problem = exercise.act()
        issue = problem
        if (problem != null) {
            hintVisible = true
            binding.practiceFeedback.setText(problemLabel(problem))
            binding.practiceFeedback.visibility = View.VISIBLE
            binding.practiceFeedback.setTextColor(ContextCompat.getColor(this, R.color.warning_text))
            form?.showError(problem.field, getString(problemLabel(problem)))
            if (exercise.lesson == PracticeLesson.FILTER) binding.practiceContext.text = contextText(exercise)
            showHint()
        } else {
            if (exercise.stage == PracticeStage.COMPLETE) markCompleted(exercise)
            hintVisible = false
            render()
        }
    }

    private fun showHint() {
        val visible = hintVisible && session?.stage != PracticeStage.COMPLETE
        binding.practiceHint.visibility = if (visible) View.VISIBLE else View.GONE
        binding.practiceHelp.setText(if (visible) R.string.guide_hide_help else R.string.guide_help)
    }

    private fun markCompleted(exercise: PracticeSession) {
        progress.edit().putStringSet("completed", completedLessons() + exercise.lesson.name).apply()
    }

    private fun completedLessons() = progress.getStringSet("completed", emptySet()).orEmpty()
        .filter { name -> PracticeLesson.entries.any { it.name == name } }.toSet()

    private fun contextText(exercise: PracticeSession): String {
        if (exercise.lesson == PracticeLesson.FILTER) {
            val transactions = exercise.filteredTransactions
            return getString(R.string.guide_filter_result, transactions.size, transactions.sumOf { it.amountAsDouble }.toCurrencyFormat()) + "\n\n" +
                if (transactions.isEmpty()) getString(R.string.guide_filter_empty) else transactions.joinToString("\n\n") {
                    getString(R.string.guide_filter_row, it.description, it.amountAsDouble.toCurrencyFormat(), it.category_id,
                        if (it.source == "scan") "Scan" else "Manual")
                }
        }
        if (exercise.stage == PracticeStage.COMPLETE) {
            val amount = (exercise.input.amount ?: 0.0).toCurrencyFormat()
            return when (exercise.lesson) {
                PracticeLesson.RECORD -> getString(R.string.guide_record_result, amount, (1000000.0 - (exercise.input.amount ?: 0.0)).toCurrencyFormat())
                PracticeLesson.EDIT -> getString(R.string.guide_edit_result, amount)
                PracticeLesson.SCAN -> getString(R.string.guide_scan_result, amount)
                PracticeLesson.BUDGET -> getString(R.string.guide_budget_result, amount, (exercise.input.transport ?: 0.0).toCurrencyFormat())
                PracticeLesson.RECURRING -> getString(R.string.guide_recurring_result, amount, exercise.nextReminderDate)
                PracticeLesson.FILTER -> error("Filter result is handled above")
            }
        }
        return getString(when (exercise.lesson) {
            PracticeLesson.RECORD -> R.string.guide_record_context
            PracticeLesson.EDIT -> R.string.guide_edit_context
            PracticeLesson.SCAN -> R.string.guide_receipt
            PracticeLesson.BUDGET -> R.string.guide_budget_context
            PracticeLesson.RECURRING -> if (exercise.stage == PracticeStage.SCHEDULED) R.string.guide_scheduled_context else R.string.guide_recurring_context
            PracticeLesson.FILTER -> error("Filter result is handled above")
        })
    }

    private fun actionLabel(exercise: PracticeSession): Int {
        if (exercise.stage == PracticeStage.COMPLETE) return R.string.guide_replay
        return when (exercise.lesson) {
            PracticeLesson.RECORD -> R.string.guide_action_save
            PracticeLesson.EDIT -> R.string.guide_action_edit
            PracticeLesson.SCAN -> if (exercise.stage == PracticeStage.START) R.string.guide_action_scan else R.string.guide_action_save
            PracticeLesson.FILTER -> R.string.guide_action_filter
            PracticeLesson.BUDGET -> if (exercise.stage == PracticeStage.START) R.string.guide_action_copy else R.string.guide_action_budget
            PracticeLesson.RECURRING -> if (exercise.stage == PracticeStage.START) R.string.guide_action_schedule else R.string.guide_action_confirm
        }
    }

    private fun hideKeyboard() {
        currentFocus?.clearFocus()
        binding.root.requestFocus()
        (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(binding.root.windowToken, 0)
    }

    private data class LessonContent(val title: Int, val description: Int, val mission: Int, val hint: Int, val icon: Int)
    private fun content(lesson: PracticeLesson) = when (lesson) {
        PracticeLesson.RECORD -> LessonContent(R.string.guide_record_title, R.string.guide_record_description, R.string.guide_record_mission, R.string.guide_record_hint, R.drawable.ic_arrow_expense)
        PracticeLesson.EDIT -> LessonContent(R.string.guide_edit_title, R.string.guide_edit_description, R.string.guide_edit_mission, R.string.guide_edit_hint, R.drawable.baseline_edit_24)
        PracticeLesson.SCAN -> LessonContent(R.string.guide_scan_title, R.string.guide_scan_description, R.string.guide_scan_mission, R.string.guide_scan_hint, R.drawable.ic_scan)
        PracticeLesson.FILTER -> LessonContent(R.string.guide_filter_title, R.string.guide_filter_description, R.string.guide_filter_mission, R.string.guide_filter_hint, R.drawable.baseline_view_list_24)
        PracticeLesson.BUDGET -> LessonContent(R.string.guide_budget_title, R.string.guide_budget_description, R.string.guide_budget_mission, R.string.guide_budget_hint, R.drawable.ic_nav_budget)
        PracticeLesson.RECURRING -> LessonContent(R.string.guide_recurring_title, R.string.guide_recurring_description, R.string.guide_recurring_mission, R.string.guide_recurring_hint, R.drawable.ic_nav_reminder)
    }

    private fun problemLabel(problem: PracticeProblem) = when (problem) {
        PracticeProblem.AMOUNT -> R.string.guide_error_amount
        PracticeProblem.TYPE -> R.string.guide_error_type
        PracticeProblem.CATEGORY -> R.string.guide_error_category
        PracticeProblem.NOTE -> R.string.guide_error_note
        PracticeProblem.REVIEW -> R.string.guide_error_review
        PracticeProblem.QUERY -> R.string.guide_error_query
        PracticeProblem.SOURCE -> R.string.guide_error_source
        PracticeProblem.RANGE -> R.string.guide_error_range
        PracticeProblem.TRANSPORT -> R.string.guide_error_transport
        PracticeProblem.REPEAT -> R.string.guide_error_repeat
        PracticeProblem.CONFIRM -> R.string.guide_error_confirm
    }

    private fun PracticeInput.toBundle() = Bundle().apply {
        amount?.let { putDouble("amount", it) }; minimum?.let { putDouble("minimum", it) }
        maximum?.let { putDouble("maximum", it) }; transport?.let { putDouble("transport", it) }
        putString("type", type); putString("category", category); putString("note", note); putString("query", query)
        putString("source", source); putString("repeat", repeat); putBoolean("reviewed", reviewed)
    }

    private fun Bundle.readInput() = PracticeInput(
        amount = if (containsKey("amount")) getDouble("amount") else null,
        type = getString("type").orEmpty(), category = getString("category").orEmpty(), note = getString("note").orEmpty(),
        query = getString("query").orEmpty(), minimum = if (containsKey("minimum")) getDouble("minimum") else null,
        maximum = if (containsKey("maximum")) getDouble("maximum") else null, source = getString("source").orEmpty(),
        repeat = getString("repeat").orEmpty(), transport = if (containsKey("transport")) getDouble("transport") else null,
        reviewed = getBoolean("reviewed")
    )
}
