package com.example.uvce_students

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.os.Bundle
import android.os.CountDownTimer
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.uvce_students.adapters.TodoAdapter
import com.example.uvce_students.models.Todo
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.progressindicator.CircularProgressIndicator
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.*

class todo : Fragment() {
    private var pomodoroTimer: CountDownTimer? = null
    private var isPomodoroRunning = false
    private var timeLeftInMillis: Long = 25 * 60 * 1000 // 25 minutes
    private val pomodoroTotalTime = 25 * 60 * 1000L

    private lateinit var pomodoroProgress: CircularProgressIndicator
    private lateinit var timerText: TextView
    private lateinit var pomodoroStartButton: MaterialButton


    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth

    private lateinit var tasksHabitsRecyclerView: RecyclerView
    private lateinit var fabAddTask: FloatingActionButton
    private lateinit var dailyProgressBar: LinearProgressIndicator

    private lateinit var todoAdapter: TodoAdapter
    private val allTodos = mutableListOf<Todo>()
    private val filteredTodos = mutableListOf<Todo>()

    private var selectedDate: Calendar = Calendar.getInstance()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_todo, container, false)

        db = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        tasksHabitsRecyclerView = view.findViewById(R.id.tasks_habits_recycler_view)
        fabAddTask = view.findViewById(R.id.fab_add_task)
        dailyProgressBar = view.findViewById(R.id.daily_progress_bar)
        pomodoroProgress = view.findViewById(R.id.pomodoro_progress)
        timerText = view.findViewById(R.id.timer_text)
        pomodoroStartButton = view.findViewById(R.id.pomodoro_start_button)

        pomodoroStartButton.setOnClickListener {
            if (isPomodoroRunning) {
                pausePomodoro()
            } else {
                startPomodoro()
            }
        }
        updateTimerUI()

        setupRecyclerView()
        setupClickListeners()
        fetchTodos()

        return view
    }
    private fun startPomodoro() {
        pomodoroTimer = object : CountDownTimer(timeLeftInMillis, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                timeLeftInMillis = millisUntilFinished
                updateTimerUI()
            }

            override fun onFinish() {
                isPomodoroRunning = false
                timeLeftInMillis = pomodoroTotalTime
                updateTimerUI()
                Toast.makeText(requireContext(), "Pomodoro Finished!", Toast.LENGTH_SHORT).show()
            }
        }.start()

        isPomodoroRunning = true
        pomodoroStartButton.text = "Pause Focus"
    }

    private fun pausePomodoro() {
        pomodoroTimer?.cancel()
        isPomodoroRunning = false
        pomodoroStartButton.text = "Resume Focus"
    }

    private fun resetPomodoro() {
        pomodoroTimer?.cancel()
        timeLeftInMillis = pomodoroTotalTime
        isPomodoroRunning = false
        updateTimerUI()
        pomodoroStartButton.text = "Start Focus"
    }
    private fun updateTimerUI() {
        val minutes = (timeLeftInMillis / 1000) / 60
        val seconds = (timeLeftInMillis / 1000) % 60
        timerText.text = String.format("%02d:%02d", minutes, seconds)

        val progressPercent = ((pomodoroTotalTime - timeLeftInMillis).toFloat() / pomodoroTotalTime * 100).toInt()
        pomodoroProgress.progress = progressPercent
    }


    private fun setupRecyclerView() {
        todoAdapter = TodoAdapter(filteredTodos,
            onTodoChecked = { todo, isChecked -> updateTodoCompletion(todo, isChecked) },
            onMenuClick = { todo, view -> showTaskMenu(todo, view) }
        )
        tasksHabitsRecyclerView.layoutManager = LinearLayoutManager(requireContext())
        tasksHabitsRecyclerView.adapter = todoAdapter
    }

    private fun setupClickListeners() {
        fabAddTask.setOnClickListener { showAddTaskDialog() }
    }

    private fun showAddTaskDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_task, null)
        val taskNameInput: EditText = dialogView.findViewById(R.id.taskNameEditText)
        val completedCheckBox: CheckBox = dialogView.findViewById(R.id.completedCheckBox)
        val habitButton: Button = dialogView.findViewById(R.id.habitToggleButton)
        val dueDateTextView: TextView = dialogView.findViewById(R.id.dueDateTextView)

        var isHabit = false
        val selectedDueDate = Calendar.getInstance()
        var isDatePicked = false

        habitButton.setOnClickListener {
            isHabit = !isHabit
            habitButton.text = if (isHabit) "Habit: Yes" else "Habit: No"
        }

        dueDateTextView.setOnClickListener {
            val now = Calendar.getInstance()
            val datePicker = DatePickerDialog(
                requireContext(),
                { _, year, month, dayOfMonth ->
                    selectedDueDate.set(year, month, dayOfMonth, 0, 0, 0)
                    selectedDueDate.set(Calendar.MILLISECOND, 0)
                    dueDateTextView.text = "Due: ${dayOfMonth}/${month + 1}/$year"
                    isDatePicked = true
                },
                now.get(Calendar.YEAR),
                now.get(Calendar.MONTH),
                now.get(Calendar.DAY_OF_MONTH)
            )
            datePicker.show()
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Add New Task/Habit")
            .setView(dialogView)
            .setPositiveButton("Add") { dialog, _ ->
                val taskName = taskNameInput.text.toString().trim()
                val completed = completedCheckBox.isChecked
                val userId = auth.currentUser?.uid ?: return@setPositiveButton

                if (taskName.isEmpty()) {
                    Toast.makeText(requireContext(), "Task cannot be empty", Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                    return@setPositiveButton
                }

                // ✅ Default due date = today (normalized to 00:00)
                if (!isDatePicked) {
                    selectedDueDate.timeInMillis = System.currentTimeMillis()
                    selectedDueDate.set(Calendar.HOUR_OF_DAY, 0)
                    selectedDueDate.set(Calendar.MINUTE, 0)
                    selectedDueDate.set(Calendar.SECOND, 0)
                    selectedDueDate.set(Calendar.MILLISECOND, 0)
                }

                val todoId = db.collection("students").document(userId)
                    .collection("todos").document().id

                val newTodo = Todo(
                    id = todoId,
                    title = taskName,
                    completed = completed,
                    isHabit = isHabit,
                    dueDate = selectedDueDate.time
                )

                db.collection("students").document(userId)
                    .collection("todos").document(todoId)
                    .set(newTodo)
                    .addOnSuccessListener {
                        Toast.makeText(requireContext(), "Task added", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener {
                        Toast.makeText(requireContext(), "Failed to add task", Toast.LENGTH_SHORT).show()
                    }

                dialog.dismiss()
            }
            .setNegativeButton("Cancel") { dialog, _ -> dialog.dismiss() }
            .show()
    }


    private fun fetchTodos() {
        val userId = auth.currentUser?.uid ?: return

        db.collection("students").document(userId).collection("todos")
            .addSnapshotListener { snapshot, e ->
                if (e != null) return@addSnapshotListener
                allTodos.clear()
                snapshot?.documents?.forEach { doc ->
                    doc.toObject(Todo::class.java)?.let { allTodos.add(it) }
                }
                filterAndDisplayTodos()
            }
    }
    private fun filterAndDisplayTodos() {
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.time

        // 🟢 Include all habits and tasks with dueDate >= today
        val tempTodos = allTodos.filter { todo ->
            todo.isHabit || todo.dueDate?.let { it >= today } == true
        }

        filteredTodos.clear()
        filteredTodos.addAll(tempTodos)
        todoAdapter.updateTodos(filteredTodos)

        // 🟡 Update progress bar
        val completedCount = filteredTodos.count { it.completed }
        dailyProgressBar.progress =
            if (filteredTodos.isEmpty()) 0 else (completedCount * 100 / filteredTodos.size)

        android.util.Log.d(
            "TODO_FILTER",
            "Showing ${filteredTodos.size} of ${allTodos.size} tasks (today + upcoming)"
        )
    }




    private fun updateTodoCompletion(todo: Todo, isChecked: Boolean) {
        val userId = auth.currentUser?.uid ?: return
        db.collection("students").document(userId).collection("todos").document(todo.id)
            .update("completed", isChecked)
    }

    private fun showTaskMenu(todo: Todo, anchor: View) {
        val popup = PopupMenu(requireContext(), anchor)
        popup.menuInflater.inflate(R.menu.task_menu, popup.menu)
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.edit_task -> { editTask(todo); true }
                R.id.delete_task -> { deleteTask(todo); true }
                else -> false
            }
        }
        popup.show()
    }

    private fun editTask(todo: Todo) { /* Implement edit logic if needed */ }

    private fun deleteTask(todo: Todo) {
        val userId = auth.currentUser?.uid ?: return
        db.collection("students").document(userId).collection("todos").document(todo.id)
            .delete()
            .addOnSuccessListener {
                allTodos.remove(todo)
               filterAndDisplayTodos()
            }
    }
}
