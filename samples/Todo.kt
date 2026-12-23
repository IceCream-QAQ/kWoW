package samples

import WowUI.Reactive.IReadOnlySignal
import wowui.kotlin.*
import wowui.kotlin.icons.*

private val spruce = Color("#185b4d")
private val charcoal = Color("#19332b")
private val mist = Color("#e4eee8")
private val linen = Color("#f5f6f1")

data class Task(val id: Int, val title: String, val done: Boolean = false)

private class TaskRow(
    item: IReadOnlySignal<Task>,
    private val toggle: (Task) -> Unit,
    private val delete: (Task) -> Unit
) : KComponent<IReadOnlySignal<Task>>(item) {
    private val task by props
    private var confirming by state(false)

    override fun body() = ui {
        val id = task.id
        HStack(spacing = 12) {
            Button(action = { toggle(task) }) {
                If({ task.done }) { Icon("check", 16, Color.white) }
            }.id("toggle-$id").size(24).cornerRadius(12).centered()
                .border(spruce).background { if (task.done) spruce else Color.white }
            Text { task.title }.id("title-$id").font(Font.body).expanded()
                .foregroundColor { if (task.done) Color.gray else charcoal }
            If({ confirming }, {
                Button("保留") { confirming = false }.id("keep-$id")
                    .padding(10, 7).foregroundColor(spruce)
                Button("确认删除") { delete(task) }.id("delete-$id")
                    .padding(12, 7).cornerRadius(8).background(Color.red).foregroundColor(Color.white)
            }, {
                Button(action = { confirming = true }) {
                    Icon("trash-2", 16, Color.gray)
                }.id("remove-$id").size(34).centered()
            })
        }.padding(16, 12).background(Color.white).cornerRadius(14)
    }
}

class Todo : View() {
    private var nextId = 4
    private var draft by state("")
    private var tasks by state(listOf(
        Task(1, "整理沿途拍下的照片"),
        Task(2, "预订周末的车票", true),
        Task(3, "给朋友寄出明信片")
    ))
    private val completed by computed { tasks.count { it.done } }

    private fun add() {
        val title = draft.trim()
        if (title.isEmpty()) return
        batch {
            tasks = tasks + Task(nextId++, title)
            draft = ""
        }
    }

    private fun toggle(selected: Task) {
        tasks = tasks.map { if (it.id == selected.id) it.copy(done = !it.done) else it }
    }

    private fun delete(selected: Task) {
        tasks = tasks.filterNot { it.id == selected.id }
    }

    override fun body() = ui {
        VStack(spacing = 20) {
            HStack(spacing = 12) {
                Text("今日清单").font(Font.title).bold().foregroundColor(charcoal)
                Text { "已完成 $completed / ${tasks.size}" }.id("summary").font(Font.caption)
                    .foregroundColor(spruce).padding(12, 5).background(mist).cornerRadius(14)
                Spacer()
                Button(action = { tasks = tasks.reversed() }) {
                    HStack(spacing = 6) {
                        Icon("arrow-down-up", 15, spruce)
                        Text("反转顺序").foregroundColor(spruce)
                    }
                }.id("reverse").padding(8)
            }
            HStack(spacing = 12) {
                TextField(::draft).id("draft").expanded().height(44).padding(14, 10)
                    .background(Color.white).border(mist).cornerRadius(10)
                    .onSubmit { add() }
                Button("添加任务") { add() }.id("add")
                    .height(44).padding(20, 10).cornerRadius(10).foregroundColor(Color.white)
                    .background(spruce).disabled { draft.isBlank() }
                    .opacity { if (draft.isBlank()) 0.5 else 1.0 }
            }
            ScrollView(spacing = 10) {
                If({ tasks.isEmpty() }) {
                    Text("清单已空").id("empty").foregroundColor(Color.gray).padding(24)
                }
                ForEachReactive({ tasks }, key = { it.id }) { item, _ ->
                    TaskRow(item, ::toggle, ::delete).id("task-${item.Value.id}")
                }
            }.id("tasks").expanded()
        }.padding(26).background(linen).fillWidth().fillHeight()
    }
}
