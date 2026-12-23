package samples

import wowui.kotlin.*

private val ink = Color("#172b2a")
private val paper = Color("#f5f6f0")
private val jade = Color("#086a5b")
private val mint = Color("#d6ebe1")

private class StepButton(private val label: String, private val action: () -> Unit) : View() {
    override fun body() = ui {
        Button(action) {
            Text(label).fontSize(28).bold().foregroundColor(if (label == "+") Color.white else jade)
        }.centered().background(if (label == "+") jade else mint).cornerRadius(14)
    }
}

class Counter : View() {
    var count by state(0)
    private val negative by computed { count < 0 }
    var builds = 0
        private set

    override fun body() = ui {
        builds++
        VStack(spacing = 16) {
            HStack {
                Text("计数器").font(Font.title).bold().foregroundColor(ink)
                Spacer()
                Button("清零") { count = 0 }
                    .id("reset").padding(16, 8).cornerRadius(16)
                    .foregroundColor(jade).border(mint)
            }
            VStack {
                Text { "$count" }.id("value").fontSize(82).bold()
                    .foregroundColor { if (negative) Color.red else ink }
            }.centered().expanded()
            HStack(spacing = 14) {
                StepButton("−") { count-- }.id("minus").expanded().height(60)
                StepButton("+") { count++ }.id("plus").expanded().height(60)
            }
        }.padding(26).background(paper).fillWidth().fillHeight()
    }
}
