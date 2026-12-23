package checks

import WowUI.AntDesign.AntRate as NativeRate
import WowUI.AntDesign.AntSlider as NativeSlider
import WowUI.AntDesign.AntProgress as NativeProgress
import WowUI.Reactive.ReactiveScheduler
import wowui.kotlin.*
import wowui.kotlin.antdesign.*
import wowui.kotlin.hosting.headless
import wowui.kotlin.localization.translations
import wowui.kotlin.router.*

private class Survey : View() {
    var level by state(30f)
    var stars by state(3f)
    lateinit var slider: NativeSlider
    lateinit var rate: NativeRate
    lateinit var progress: NativeProgress
    override fun body() = ui {
        AntCard("Settings") {
            VStack(spacing = 12) {
                AntTag("Draft")
                AntSlider(::level, step = 5f).Ref { slider = it }
                AntProgress { level }.Ref { progress = it }
                AntDivider("Review")
                AntRate(::stars, allowHalf = true).Ref { rate = it }
                AntAlert("Changes are local")
                AntLink("Reset") { level = 0f }
            }.id("survey")
        }
    }
}

fun moduleChecks() {
    val survey = Survey()
    val baseline = ReactiveScheduler.Current.ActiveEffectsCount
    headless(survey, configure = { antDesign() }) {
        check(!element("survey").IsNone)
        check(survey.slider.CurrentValue == 30f && survey.progress.ClampedPercent == 30f)
        survey.slider.SetValue(61f)
        survey.rate.SetValue(4.5f, false)
        RenderFrame(16.0)
        check(survey.level == 60f && survey.progress.ClampedPercent == 60f)
        check(survey.stars == 4.5f && survey.rate.CurrentValue == 4.5f)
    }
    check(ReactiveScheduler.Current.ActiveEffectsCount == baseline)

    val messages = translations("en-US", fallback = "zh") {
        language("en") {
            this["total"] = "empty|one|{count} items"
            this["hello"] = "Hello {name}"
        }
        language("zh") { this["title"] = "标题" }
    }
    check(messages.plural("total", 0) == "empty")
    check(messages.plural("total", 1) == "one")
    check(messages.plural("total", 3) == "3 items")
    check(messages.format("hello", "name", "Ada") == "Hello Ada")
    check(messages["title"] == "标题" && messages["missing"] == "missing")

    val table = routes {
        route("/items/:id:int") { ctx -> view { Text(ctx.Params.GetString("id", "")) } }
        redirect("/", "/items/1")
        fallback { view { Text("404") } }
    }
    val match = table.Match("/items/42?mode=edit")
    check(!match.IsNotFound && match.Params.GetString("id", "") == "42")
    check(match.Location.Query.GetString("mode", "") == "edit")
    check(table.Match("/items/abc").IsNotFound)
    check(table.Match("/").RedirectTo == "/items/1")
}
