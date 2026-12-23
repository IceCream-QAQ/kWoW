package samples.catalog

import WowUI.AntDesign.AntAutoCompleteOption
import WowUI.AntDesign.AntButtonType
import WowUI.AntDesign.AntFormController
import WowUI.AntDesign.AntFormLayout
import WowUI.AntDesign.AntMentionOption
import WowUI.AntDesign.AntUploadFile
import WowUI.AntDesign.AntUploadFileStatus
import WowUI.AntDesign.FormRules
import wowui.kotlin.*
import wowui.kotlin.antdesign.*

internal class Inputs : Demo(
    "/inputs", "text-cursor-input", "输入与联想", "Text inputs",
    "输入城市名获得建议，输入 @ 提及成员。密码和验证码仅用于演示。", "Try a city name or mention a teammate with @. Use sample values only.",
    "Input InputNumber InputOtp InputPassword InputSearch TextArea AutoComplete Mentions",
    """
    AntInput("Name", ::name, clearable = true)
    AntInputNumber(::amount, 1.0, 99.0)
    AntTextArea("Notes", ::notes, rows = 3, maxLength = 120)
    """
) {
    var name by state("Cape Light")
    private var amount by state<Double?>(3.0)
    private var pin by state("24")
    private var password by state("sample")
    private var search by state("")
    private var result by state("—")
    private var notes by state("")
    private var city by state("")
    private var mention by state("")

    override fun UiScope.render(p: Look) {
        HStack(spacing = 16) {
            panel(p, p.t("基础输入", "Basic fields")) {
                AntInput(p.t("名称", "Name"), ::name, true)
                AntInputNumber(::amount, 1.0, 99.0)
                AntInputPassword(p.t("示例密码", "Demo password"), ::password)
                note(p) { p.t("六位验证码", "Six-digit code") }
                AntInputOtp(::pin)
                note(p) { "$name  ·  " + (amount?.toInt()?.toString() ?: "—") + "  ·  ${pin.length}/6" }
            }.width(0).expanded().height(334)
            panel(p, p.t("搜索与建议", "Search and suggestions")) {
                AntInputSearch(p.t("按回车搜索", "Press Enter to search"), ::search) { result = it }
                    .Configure { it.EnterButtonText = p.t("搜索", "Search") }
                note(p) { p.t("上次搜索", "Last query") + "   " + result }
                AntAutoComplete(::city, listOf("Osaka", "Oslo", "Oxford", "Porto").map {
                    AntAutoCompleteOption(it, it, false)
                }, p.t("试着输入 O", "Try O"))
                AntMentions(::mention, listOf("Ada", "Mika", "Lin").map {
                    AntMentionOption(it, it, false)
                }, p.t("输入 @ 提及成员", "Type @ for members"))
                note(p) { "$city   $mention" }
            }.width(0).expanded().height(334)
        }
        panel(p, p.t("多行文本", "Notes")) {
            AntTextArea(p.t("记录巡检情况", "Write an observation"), ::notes, 3, 120)
                .Configure { it.ShowCount = true; it.AllowClear = true }
        }
    }
}

internal class Forms : Demo(
    "/forms", "clipboard-list", "表单与上传", "Forms and upload",
    "填写站名并提交校验。附件使用本地示例数据，不会上传文件。", "Validate a station name. Attachments are local examples and never leave the app.",
    "Form FormItem Upload UploadDragger",
    """
    AntForm(controller) {
        AntFormItem("name", "Station", ::name, rules) { AntInput("Name", ::name) }
    }
    """
) {
    private var name by state("")
    private var status by state("—")
    private var fileNames by state("—")
    private var serial = 0
    private fun examples() = listOf(AntUploadFile("file-${++serial}", "station-$serial.csv", 2048L,
        AntUploadFileStatus.Done, 100f, null, null)).antItems()

    override fun UiScope.render(p: Look) {
        val controller = AntFormController()
        val rules = listOf(FormRules.Required<String>(p.t("请填写站名", "Enter a name")),
            FormRules.MinLength(2, p.t("至少两个字符", "At least two characters")))
        panel(p, p.t("字段校验", "Validation")) {
            AntForm(controller, AntFormLayout.Vertical) {
                AntFormItem("station", p.t("站名", "Station"), ::name, rules) {
                    AntInput(p.t("至少两个字符", "Two characters or more"), ::name, true)
                }
            }
            AntSpace {
                AntButton(p.t("提交", "Submit"), AntButtonType.Primary) {
                    status = if (controller.Validate()) p.t("已通过", "Valid") else p.t("请检查输入", "Check the field")
                }
                AntButton(p.t("清空", "Clear")) { controller.ResetFields(); name = ""; status = "—" }
            }
            Text { status }.id("form-status").foregroundColor(p.muted)
        }
        panel(p, p.t("附件", "Attachments")) {
            AntUpload(".csv", true) { files -> fileNames = files.joinToString { it.Name } }
                .Configure { it.FileSelector = { examples() } }
            AntUploadDragger(p.t("拖入 CSV 或点击添加示例", "Drop CSV or click for a sample"), "CSV", ".csv") { files ->
                fileNames = files.joinToString { it.Name }
            }.Configure { it.FileSelector = { examples() } }
            note(p) { fileNames }.id("file-list")
        }
    }
}
