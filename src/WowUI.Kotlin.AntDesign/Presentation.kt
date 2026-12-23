package wowui.kotlin.antdesign

import System.TimeSpan
import WowUI.AntDesign.AntAvatarItem
import WowUI.AntDesign.AntAvatarSize
import WowUI.AntDesign.AntCarouselSlide
import WowUI.AntDesign.AntCollapseItem
import WowUI.AntDesign.AntDescriptionItem
import WowUI.AntDesign.AntFloatButtonGroupTrigger
import WowUI.AntDesign.AntIconName
import WowUI.AntDesign.AntTimelineItem
import WowUI.AntDesign.AntTreeNode
import WowUI.AntDesign.AntTypographyType
import wowui.kotlin.Color
import wowui.kotlin.UiScope
import wowui.kotlin.children
import kotlin.reflect.KMutableProperty0

fun UiScope.AntTitle(text: String, level: Int = 1) =
    component(WowUI.AntDesign.AntTitle()).Configure { it.Text = text; it.Level = level }

fun UiScope.AntText(text: String, type: AntTypographyType = AntTypographyType.Default, strong: Boolean = false) =
    component(WowUI.AntDesign.AntText()).Configure { it.Text = text; it.Type = type; it.Strong = strong }

fun UiScope.AntParagraph(text: String, ellipsis: Boolean = false) =
    component(WowUI.AntDesign.AntParagraph()).Configure { it.Text = text; it.Ellipsis = ellipsis }

fun UiScope.AntIcon(name: AntIconName, size: Int = 18, color: Color? = null) =
    component(WowUI.AntDesign.AntIcon()).Configure {
        it.Name = name
        it.Size = size.toFloat()
        it.Color = color?.native
        it.Animations = antWindow()?.Animations
    }

fun UiScope.AntFloatButton(icon: AntIconName, description: String = "", action: () -> Unit) =
    component(WowUI.AntDesign.AntFloatButton()).Configure {
        it.Icon = icon
        it.Description = description
        it.OnClick = { action() }
    }

fun UiScope.AntFloatButtonGroup(trigger: AntFloatButtonGroupTrigger = AntFloatButtonGroupTrigger.Click,
                                content: UiScope.() -> Unit) =
    component(WowUI.AntDesign.AntFloatButtonGroup()).Configure { it.Trigger = trigger }.children(content)

fun UiScope.AntAvatar(text: String, size: AntAvatarSize = AntAvatarSize.Default, background: Color? = null) =
    component(WowUI.AntDesign.AntAvatar()).Configure {
        it.Text = text
        it.Size = size
        it.BackgroundColor = background?.native
    }

fun UiScope.AntAvatarGroup(items: List<AntAvatarItem>, max: Int? = null) =
    component(WowUI.AntDesign.AntAvatarGroup()).Configure { it.Items = items.antItems(); it.MaxCount = max }

fun UiScope.AntBadge(count: Int, dot: Boolean = false, content: UiScope.() -> Unit = {}) =
    component(WowUI.AntDesign.AntBadge()).Configure { it.Count = count; it.Dot = dot }.children(content)

fun UiScope.AntBadgeRibbon(text: String, color: Color? = null, content: UiScope.() -> Unit) =
    component(WowUI.AntDesign.AntBadgeRibbon()).Configure {
        it.Text = text
        it.Color = color?.native
    }.children(content)

fun UiScope.AntCardGrid(hoverable: Boolean = true, content: UiScope.() -> Unit) =
    component(WowUI.AntDesign.AntCardGrid()).Configure { it.Hoverable = hoverable }.children(content)

fun UiScope.AntCardMeta(title: String, description: String, avatar: String? = null) =
    component(WowUI.AntDesign.AntCardMeta()).Configure {
        it.Title = title
        it.Description = description
        it.AvatarText = avatar
    }

fun UiScope.AntCarousel(slides: List<AntCarouselSlide>, height: Int = 160, autoplay: Boolean = false) =
    component(WowUI.AntDesign.AntCarousel()).Configure {
        it.Slides = slides.antItems()
        it.Height = height.toFloat()
        it.Autoplay = autoplay
    }

fun UiScope.AntCheckableTag(label: String, checked: KMutableProperty0<Boolean>) =
    component(WowUI.AntDesign.AntCheckableTag()).Configure { tag ->
        tag.Text = label
        tag.OnChange = { checked.set(it) }
    }.Bind { it.Checked = checked.get() }

fun UiScope.AntCollapse(items: List<AntCollapseItem>, active: KMutableProperty0<List<String>>,
                        accordion: Boolean = false) =
    component(WowUI.AntDesign.AntCollapse()).Configure { box ->
        box.Items = items.antItems()
        box.Accordion = accordion
        box.OnChange = { active.set(it.values()) }
    }.Bind { it.ActiveKeys = active.get().antItems() }

fun UiScope.AntDescriptions(items: List<AntDescriptionItem>, columns: Int = 2, bordered: Boolean = false) =
    component(WowUI.AntDesign.AntDescriptions()).Configure {
        it.Items = items.antItems()
        it.Column = columns
        it.Bordered = bordered
    }

fun UiScope.AntEmpty(description: String) =
    component(WowUI.AntDesign.AntEmpty()).Configure { it.Description = description }

fun UiScope.AntImage(src: String, alt: String, width: Int, height: Int, preview: Boolean = true) =
    component(WowUI.AntDesign.AntImage()).Configure {
        it.Src = src
        it.Alt = alt
        it.Width = width.toFloat()
        it.Height = height.toFloat()
        it.Preview = preview
        it.OverlayManager = antWindow()?.Overlays
    }

fun UiScope.AntImagePreviewGroup(images: List<String>, width: Int = 120, height: Int = 80) =
    component(WowUI.AntDesign.AntImagePreviewGroup()).Configure {
        it.Items = images.antItems()
        it.ItemWidth = width.toFloat()
        it.ItemHeight = height.toFloat()
        it.OverlayManager = antWindow()?.Overlays
    }

fun UiScope.AntQRCode(value: String, size: Int = 128) =
    component(WowUI.AntDesign.AntQRCode()).Configure { it.Value = value; it.Size = size.toFloat() }

fun UiScope.AntStatistic(title: String, value: String, suffix: String = "") =
    component(WowUI.AntDesign.AntStatistic()).Configure {
        it.Title = title
        it.TextValue = value
        it.Suffix = suffix
    }

fun UiScope.AntStatisticCountdown(title: String, seconds: Int, onFinish: () -> Unit = {}) =
    component(WowUI.AntDesign.AntStatisticCountdown()).Configure {
        it.Title = title
        it.Duration = TimeSpan.FromSeconds(seconds.toDouble())
        it.AutoTick = true
        it.OnFinish = { onFinish() }
    }

fun UiScope.AntTimeline(items: List<AntTimelineItem>, reverse: Boolean = false) =
    component(WowUI.AntDesign.AntTimeline()).Configure { it.Items = items.antItems(); it.Reverse = reverse }

fun UiScope.AntTree(nodes: List<AntTreeNode>, selected: KMutableProperty0<List<String>>,
                    expandAll: Boolean = false) =
    component(WowUI.AntDesign.AntTree()).Configure { tree ->
        tree.TreeData = nodes.antItems()
        tree.DefaultExpandAll = expandAll
        tree.OnSelect = { selected.set(it.values()) }
    }.Bind { it.SelectedKeys = selected.get().antItems() }

fun UiScope.AntDirectoryTree(nodes: List<AntTreeNode>, expandAll: Boolean = false,
                             onSelect: (List<String>) -> Unit = {}) =
    component(WowUI.AntDesign.AntDirectoryTree()).Configure { tree ->
        tree.TreeData = nodes.antItems()
        tree.DefaultExpandAll = expandAll
        tree.OnSelect = { onSelect(it.values()) }
    }
