package com.rishugh.docal.data

import android.content.Context
import android.content.SharedPreferences
import com.rishugh.docal.model.Goal
import com.rishugh.docal.model.RepeatFrequency
import com.rishugh.docal.model.RepeatRule
import com.rishugh.docal.model.Task
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

class TaskRepository(context: Context? = null) {
    private val appContext = context?.applicationContext
    private val ioScope = CoroutineScope(Dispatchers.IO)

    // Pre-warm SharedPreferences immediately in construction (Android loads the XML file
    // asynchronously on a background thread as soon as getSharedPreferences is invoked).
    private val prefs: SharedPreferences? =
        appContext?.getSharedPreferences("docal_prefs", Context.MODE_PRIVATE)

    @Volatile
    private var inMemoryTasks: List<Task>? = null

    @Volatile
    private var inMemoryGoals: List<Goal>? = null

    fun getTasks(): List<Task> {
        inMemoryTasks?.let { return it }

        if (appContext == null) {
            val samples = createSampleTasks()
            inMemoryTasks = samples
            return samples
        }
        val p = prefs ?: return createSampleTasks().also { inMemoryTasks = it }
        val json = p.getString(KEY_TASKS, null)
        if (json.isNullOrBlank()) {
            val initialTasks = createSampleTasks()
            inMemoryTasks = initialTasks
            saveTasks(initialTasks)
            return initialTasks
        }
        val parsed = try {
            parseTasksJson(json)
        } catch (_: Exception) {
            createSampleTasks()
        }
        inMemoryTasks = parsed
        return parsed
    }

    fun saveTasks(tasks: List<Task>) {
        inMemoryTasks = tasks
        if (appContext == null) return
        ioScope.launch {
            prefs?.edit()?.putString(KEY_TASKS, serializeTasksJson(tasks))?.apply()
        }
    }

    fun getGoals(): List<Goal> {
        inMemoryGoals?.let { return it }
        if (appContext == null) {
            inMemoryGoals = emptyList()
            return emptyList()
        }
        val p = prefs ?: return emptyList<Goal>().also { inMemoryGoals = it }
        val json = p.getString(KEY_GOALS, null)
        if (json.isNullOrBlank()) {
            inMemoryGoals = emptyList()
            return emptyList()
        }
        val parsed = try {
            parseGoalsJson(json)
        } catch (_: Exception) {
            emptyList()
        }
        inMemoryGoals = parsed
        return parsed
    }

    fun saveGoals(goals: List<Goal>) {
        inMemoryGoals = goals
        if (appContext == null) return
        ioScope.launch {
            prefs?.edit()?.putString(KEY_GOALS, serializeGoalsJson(goals))?.apply()
        }
    }

    private fun parseGoalsJson(json: String): List<Goal> {
        val arr = JSONArray(json)
        val count = arr.length()
        val result = ArrayList<Goal>(count)
        for (i in 0 until count) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString("id", "").ifEmpty { UUID.randomUUID().toString() }
            val title = obj.optString("title", "")
            if (title.isBlank()) continue
            val color = obj.optLong("color", 0xFF4F46E5L)
            result.add(Goal(id = id, title = title, color = color))
        }
        return result
    }

    private fun serializeGoalsJson(goals: List<Goal>): String {
        val arr = JSONArray()
        for (goal in goals) {
            val obj = JSONObject()
            obj.put("id", goal.id)
            obj.put("title", goal.title)
            obj.put("color", goal.color)
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun parseTasksJson(json: String): List<Task> {
        val arr = JSONArray(json)
        val count = arr.length()
        val result = ArrayList<Task>(count)
        for (i in 0 until count) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString("id", "").ifEmpty { UUID.randomUUID().toString() }
            val title = obj.optString("title", "")
            val description = obj.optString("description", "")
            val dateStr = if (obj.isNull("date")) "" else obj.optString("date", "")
            val date = if (dateStr.isNotEmpty()) runCatching { LocalDate.parse(dateStr) }.getOrNull() else null
            val timeStr = if (obj.isNull("time")) "" else obj.optString("time", "")
            val time = if (timeStr.isNotEmpty()) runCatching { LocalTime.parse(timeStr) }.getOrNull() else null
            val durationMinutes = obj.optInt("durationMinutes", 15).coerceAtLeast(15)
            val color = obj.optLong("color", 0xFF64748BL)
            val goalIdStr = if (obj.isNull("goalId")) "" else obj.optString("goalId", "")
            val goalId = goalIdStr.ifEmpty { null }
            val isCompleted = obj.optBoolean("isCompleted", false)

            val repeatObj = obj.optJSONObject("repeat")
            val repeat = if (repeatObj != null) {
                val freqStr = repeatObj.optString("frequency", "NONE")
                val freq = runCatching { RepeatFrequency.valueOf(freqStr) }.getOrDefault(RepeatFrequency.NONE)
                val interval = repeatObj.optInt("interval", 1).coerceAtLeast(1)
                val daysArr = repeatObj.optJSONArray("daysOfWeek")
                val days = if (daysArr != null && daysArr.length() > 0) {
                    val set = HashSet<DayOfWeek>(daysArr.length())
                    for (j in 0 until daysArr.length()) {
                        val dStr = daysArr.optString(j, "")
                        runCatching { DayOfWeek.valueOf(dStr) }.getOrNull()?.let { set.add(it) }
                    }
                    set
                } else {
                    emptySet()
                }
                RepeatRule(frequency = freq, interval = interval, daysOfWeek = days)
            } else {
                RepeatRule.Never
            }

            val untilStr = if (obj.isNull("repeatUntil")) "" else obj.optString("repeatUntil", "")
            val repeatUntil = if (untilStr.isNotEmpty()) runCatching { LocalDate.parse(untilStr) }.getOrNull() else null

            val excludedDates = parseDateList(obj.optJSONArray("excludedDates"))
            val completedDates = parseDateList(obj.optJSONArray("completedDates"))

            result.add(
                Task(
                    id = id,
                    title = title,
                    description = description,
                    date = date,
                    time = time,
                    durationMinutes = durationMinutes,
                    color = color,
                    goalId = goalId,
                    isCompleted = isCompleted,
                    repeat = repeat,
                    repeatUntil = repeatUntil,
                    excludedDates = excludedDates,
                    completedDates = completedDates
                )
            )
        }
        return result
    }

    private fun parseDateList(arr: JSONArray?): List<LocalDate> {
        if (arr == null || arr.length() == 0) return emptyList()
        val list = ArrayList<LocalDate>(arr.length())
        for (i in 0 until arr.length()) {
            val s = arr.optString(i, "")
            if (s.isNotEmpty()) {
                runCatching { LocalDate.parse(s) }.getOrNull()?.let { list.add(it) }
            }
        }
        return list
    }

    private fun serializeTasksJson(tasks: List<Task>): String {
        val arr = JSONArray()
        for (task in tasks) {
            val obj = JSONObject()
            obj.put("id", task.id)
            obj.put("title", task.title)
            obj.put("description", task.description)
            if (task.date != null) obj.put("date", task.date.toString())
            if (task.time != null) obj.put("time", task.time.toString())
            obj.put("durationMinutes", task.durationMinutes)
            obj.put("color", task.color)
            if (task.goalId != null) obj.put("goalId", task.goalId)
            obj.put("isCompleted", task.isCompleted)

            val repeatObj = JSONObject()
            repeatObj.put("frequency", task.repeat.frequency.name)
            repeatObj.put("interval", task.repeat.interval)
            val daysArr = JSONArray()
            for (d in task.repeat.daysOfWeek) {
                daysArr.put(d.name)
            }
            repeatObj.put("daysOfWeek", daysArr)
            obj.put("repeat", repeatObj)

            if (task.repeatUntil != null) obj.put("repeatUntil", task.repeatUntil.toString())

            if (task.excludedDates.isNotEmpty()) {
                val exArr = JSONArray()
                for (d in task.excludedDates) exArr.put(d.toString())
                obj.put("excludedDates", exArr)
            }
            if (task.completedDates.isNotEmpty()) {
                val compArr = JSONArray()
                for (d in task.completedDates) compArr.put(d.toString())
                obj.put("completedDates", compArr)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun createSampleTasks(): List<Task> {
        val today = LocalDate.now()
        return listOf(
            Task(
                title = "Morning Standup",
                date = today,
                time = LocalTime.of(9, 30),
                durationMinutes = 30,
                color = 0xFF0F9D58,
                description = "Daily team sync"
            ),
            Task(
                title = "App Design Review",
                date = today,
                time = LocalTime.of(14, 0),
                durationMinutes = 60,
                color = 0xFF4285F4,
                description = "Review mockups with the design team"
            ),
            Task(title = "Buy Groceries", description = "Milk, eggs, bread"),
            Task(title = "Read Documentation")
        )
    }

    companion object {
        private const val KEY_TASKS = "tasks_list_v5"
        private const val KEY_GOALS = "goals_list_v1"
    }
}
