package wowui.kotlin.antdesign

import WowUI.AntDesign.AntAlert as NativeAlert
import WowUI.AntDesign.AntAlertType
import WowUI.AntDesign.AntCard as NativeCard
import WowUI.AntDesign.AntDivider as NativeDivider
import WowUI.AntDesign.AntProgress as NativeProgress
import WowUI.AntDesign.AntTag as NativeTag
import WowUI.AntDesign.AntTagColor
import wowui.kotlin.UiScope
import wowui.kotlin.children

fun UiScope.AntCard(title: String? = null, content: UiScope.() -> Unit) =
    component(NativeCard()).Configure { it.Title = title }.children(content)

fun UiScope.AntTag(text: String, color: AntTagColor = AntTagColor.Default) =
    component(NativeTag()).Configure {
        it.Text = text
        it.Color = color
    }

fun UiScope.AntAlert(message: String, type: AntAlertType = AntAlertType.Info,
                     description: String? = null) =
    component(NativeAlert()).Configure {
        it.Message = message
        it.Type = type
        it.Description = description
    }

fun UiScope.AntDivider(text: String? = null, dashed: Boolean = false) =
    component(NativeDivider()).Configure {
        it.Text = text
        it.Dashed = dashed
    }

fun UiScope.AntProgress(percent: () -> Float) =
    component(NativeProgress()).Bind { it.Percent = percent() }
