package com.example.uvce_students.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.uvce_students.R
import com.example.uvce_students.models.Todo
import java.text.SimpleDateFormat
import java.util.*

class TodoAdapter(
    private var todos: List<Todo>,
    private val onTodoChecked: (Todo, Boolean) -> Unit,
    private val onMenuClick: (Todo, View) -> Unit
) : RecyclerView.Adapter<TodoAdapter.TodoViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TodoViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_task_habit, parent, false)
        return TodoViewHolder(view)
    }

    override fun onBindViewHolder(holder: TodoViewHolder, position: Int) {
        val todo = todos[position]
        holder.bind(todo)

        // Avoid triggering listener during recycling
        holder.taskHabitCheckbox.setOnCheckedChangeListener(null)
        holder.taskHabitCheckbox.isChecked = todo.completed
        holder.taskHabitCheckbox.setOnCheckedChangeListener { _, isChecked ->
            onTodoChecked(todo, isChecked)
        }

        holder.moreOptionsButton.setOnClickListener {
            onMenuClick(todo, it)
        }
    }

    override fun getItemCount(): Int = todos.size

    fun updateTodos(newTodos: List<Todo>) {
        this.todos = newTodos
        notifyDataSetChanged()
    }

    class TodoViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val taskHabitCheckbox: CheckBox = itemView.findViewById(R.id.task_habit_checkbox)
        private val taskHabitTitle: TextView = itemView.findViewById(R.id.task_habit_title)
        private val taskHabitDueDate: TextView = itemView.findViewById(R.id.task_habit_due_date)
        private val taskHabitCourse: TextView = itemView.findViewById(R.id.task_habit_course)
        private val habitIcon: ImageView = itemView.findViewById(R.id.habit_button)
        val moreOptionsButton: ImageButton = itemView.findViewById(R.id.more_options_button)

        fun bind(todo: Todo) {
            taskHabitTitle.text = todo.title

            if (todo.isHabit) {
                habitIcon.visibility = View.VISIBLE
                taskHabitDueDate.visibility = View.GONE
                taskHabitCourse.visibility = View.GONE
            } else {
                habitIcon.visibility = View.GONE
                taskHabitDueDate.visibility = View.VISIBLE
                taskHabitCourse.visibility = View.VISIBLE

                todo.dueDate?.let {
                    val sdf = SimpleDateFormat("MMM d", Locale.getDefault())
                    taskHabitDueDate.text = "Due: ${sdf.format(it)}"
                } ?: run {
                    taskHabitDueDate.text = ""
                }

                // Display course name or fallback
                taskHabitCourse.text = todo.courseName ?: todo.courseId ?: ""
            }
        }
    }
}
