package samples.catalog

internal fun sections() = listOf(
    Section("基础控件", "Basics", listOf(::Studio, ::Basics, ::Layouts, ::Shell, ::Navigation)),
    Section("数据录入", "Data entry", listOf(::Inputs, ::Choices, ::Dates, ::Forms)),
    Section("数据展示", "Data display", listOf(::Cards, ::Media, ::Records, ::Trees)),
    Section("反馈与浮层", "Feedback", listOf(::Status, ::Popups, ::MessagesDemo))
)
