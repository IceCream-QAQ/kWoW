package shadcn

import System.Math
import WowUI.Core.*
import WowUI.Layout.JustifyContent
import WowUI.Lucide.Icons.LucideCheck
import WowUI.Lucide.Icons.LucideIcon
import WowUI.Lucide.Icons.LucideLoaderCircle
import WowUI.Lucide.Icons.LucideMinus
import WowUI.Platform.Abstractions.InputServicesAmbient
import WowUI.Reactive.ReactiveScheduler
import WowUI.Style.ColorRgba
import WowUI.Style.CssTextDecorationLine
import WowUI.Style.Optional
import kotlin.clr.ClrRef

internal class ButtonColors(val background: ColorRgba, val foreground: ColorRgba, val outlined: Boolean = false)

internal fun ShadTheme.buttonColors(variant: Variant, hover: Boolean): ButtonColors {
    val transparent = ColorRgba(0u, 0u, 0u, 0u)
    return when (variant) {
        Variant.Secondary -> ButtonColors(if (hover) Muted else Secondary, SecondaryForeground)
        Variant.Outline -> {
            val fill =
                when {
                    IsDark || Style == ShadStyle.Maia -> tintInput(if (hover) 0.5f else 0.3f)
                    hover -> Muted
                    else -> Background
                }
            ButtonColors(fill, Foreground, true)
        }
        Variant.Ghost -> ButtonColors(if (hover) Accent else transparent, if (hover) AccentForeground else Foreground)
        Variant.Destructive -> {
            val alpha = (if (IsDark) 0.2f else 0.1f) + (if (hover) 0.1f else 0f)
            ButtonColors(Destructive.WithAlpha(alpha), Destructive)
        }
        Variant.Link -> ButtonColors(transparent, Primary)
        Variant.Success,
        Variant.Warning,
        Variant.Info -> ButtonColors(Status(variant), ColorRgba(255u, 255u, 255u))
        else -> ButtonColors(if (hover) Primary.WithAlpha(0.8f) else Primary, PrimaryForeground)
    }
}

@kotlin.clr.ClrEnum
enum class Variant(value: Int) {
    Default(0),
    Secondary(1),
    Outline(2),
    Ghost(3),
    Destructive(4),
    Link(5),
    Success(6),
    Warning(7),
    Info(8),
    Muted(9),
    Tinted(10),
    Exception(11),
}

@kotlin.clr.ClrEnum
enum class Size(value: Int) {
    Default(0),
    Xs(1),
    Sm(2),
    Lg(3),
    Icon(4),
    IconXs(5),
    IconSm(6),
    IconLg(7),
}

@kotlin.clr.ClrEnum
enum class ButtonType(value: Int) {
    Button(0),
    Submit(1),
    Reset(2),
}

class Button : ShadControl() {
    var Type: ButtonType = shadcn.ButtonType.Button
    var Value: String? = null
    var OnSubmit: System.Action? = null
    var OnReset: System.Action? = null
    var OnInvalid: System.Action? = null
    var Text: String = ""
    var Variant: Variant = shadcn.Variant.Default
    var Size: Size = shadcn.Size.Default
    var OnClick: System.Action? = null
    var Loading: Boolean = false
    var CopyValue: String? = null
    var Copied: Boolean = false
    var CopiedChanged: System.Action1<Boolean>? = null

    private var _copiedFor = 0.0
    private lateinit var _loader: ConditionalSlot
    private var _label = NodeId.None

    protected override fun IsDisabled(node: NodeId): Boolean = Disabled || Loading

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        activate(
            root,
            handler@{
                if (
                    CopyValue != null && InputServicesAmbient.TryGetClipboard(HostArena)?.SetText(CopyValue!!) == true
                ) {
                    _copiedFor = 1500.0
                    Copied = true
                    OnParametersUpdated()
                    CopiedChanged?.invoke(true)
                }
                OnClick?.invoke()
                if (RootNode.IsNone) return@handler
                if (Type == shadcn.ButtonType.Reset) {
                    FindAncestor<shadcn.Form>()?.Reset()
                    OnReset?.invoke()
                }
                if (Type == shadcn.ButtonType.Submit) {
                    val form = FindAncestor<shadcn.Form>()
                    if (form != null) form.Submit { valid -> if (valid) OnSubmit?.invoke() else OnInvalid?.invoke() }
                    else OnSubmit?.invoke()
                }
            },
        )
        _loader = NewBranch(root, d)
        if (!MountSlot(ctx, root, d)) _label = ctx.value.CreateText(root, Text, PartId("label"))
        _loader.SetTrailingNode(HostArena.GetTopology(root).FirstChild)
    }

    private fun loadingIcon(
        ctx: ClrRef<ComponentMountContext>,
        parent: NodeId,
        before: NodeId,
        d: ClrRef<DisposableBag>,
    ) {
        val icon = MountPartIcon(ctx, parent, d, "loader", LucideLoaderCircle.Data, 14f, before)
        icon.Spin = true
    }

    protected override fun OnMounted() {
        super.OnMounted()
        if (CopyValue != null)
            WatchAnimationFrames(
                handler@{ ms ->
                    _copiedFor -= ms
                    if (_copiedFor > 0.0) return@handler
                    Copied = false
                    OnParametersUpdated()
                    CopiedChanged?.invoke(false)
                }
            ) {
                _copiedFor > 0.0
            }
    }

    protected override fun Update(theme: ShadTheme) {
        val hover = IsNodeHovered(RootNode)
        val parts = theme.buttonColors(Variant, hover)
        val background = parts.background
        val color = parts.foreground
        val border = parts.outlined
        val metrics = theme.metrics
        val height = metrics.heights.forSize(Size)
        val font =
            when {
                (Size == shadcn.Size.Xs || Size == shadcn.Size.IconXs) ->
                    if (theme.Style == shadcn.ShadStyle.Mira) 10f else 12f
                (Size == shadcn.Size.Sm || Size == shadcn.Size.IconSm) && theme.Style == shadcn.ShadStyle.Nova -> 12.8f
                else -> theme.labelSize
            }
        ApplyControlState(RootNode, SemanticsRole.Button, AriaLabel ?: Text)
        HostArena.SetStateFlag(RootNode, ElementStateFlags.Loading, Loading)
        _loader.Update(Loading, WowSlot { p0, p1, p2, p3 -> loadingIcon(p0, p1, p2, p3) })
        SetPartText(_label, if (Copied) local("已复制", "Copied") else theme.caption(Text))
        StyleNode(RootNode) { s ->
            s.FlexRow()
                .AlignCenter()
                .JustifyCenter()
                .Gap(if (height <= 28f) 4f else 6f)
                .Height(height)
                .FontWeight(theme.labelWeight)
                .FontSize(font)
                .Color(color)
                .Background(background)
                .BorderRadius(Math.Min(height / 2f, theme.controlRadius))
            if (
                (((Size == shadcn.Size.Icon || Size == shadcn.Size.IconXs) || Size == shadcn.Size.IconSm) ||
                    Size == shadcn.Size.IconLg)
            )
                s.Width(height)
            else s.Padding(0f, metrics.padding.forSize(Size))
            if (border) s.Border(1f, if (theme.IsDark) theme.Input else theme.Border)
            val group = FindAncestor<shadcn.ButtonGroup>()
            if (
                (group != null && group.Separated == false && group.RenderSeparator == null) &&
                    !group.HasSlot("separator")
            ) {
                val edge = HostArena.GetTopology(RootNode)
                if (!edge.PrevSibling.IsNone) {
                    s.Declaration.BorderTopLeftRadius = Optional<Float>(true, 0f)
                    if (group.Vertical) s.Declaration.BorderTopRightRadius = Optional<Float>(true, 0f)
                    else s.Declaration.BorderBottomLeftRadius = Optional<Float>(true, 0f)
                    if (border)
                        s.Declaration.Border =
                            Optional<EdgeInsets>(
                                true,
                                if (group.Vertical) EdgeInsets(0f, 1f, 1f, 1f) else EdgeInsets(1f, 1f, 1f, 0f),
                            )
                }
                if (!edge.NextSibling.IsNone) {
                    s.Declaration.BorderBottomRightRadius = Optional<Float>(true, 0f)
                    if (group.Vertical) s.Declaration.BorderBottomLeftRadius = Optional<Float>(true, 0f)
                    else s.Declaration.BorderTopRightRadius = Optional<Float>(true, 0f)
                }
            }
            if (border && theme.Style == shadcn.ShadStyle.Vega) s.BoxShadow(DefaultShadow)
            if (theme.editorial) s.Declaration.LetterSpacing = Optional<Float>(true, 1.2f)
            if (Variant == shadcn.Variant.Link && hover)
                s.Declaration.TextDecorationLine =
                    Optional<CssTextDecorationLine>(true, CssTextDecorationLine.Underline)
            focusRing(s, theme, RootNode)
        }
    }
}

abstract class ShadCheckable : ShadControl() {
    var Label: String = ""
    var Checked: Boolean = false
    var CheckedChanged: System.Action1<Boolean>? = null
    var BeforeChange: System.Func3<Boolean, Boolean, Boolean>? = null
    var Value: String? = null
    var BeforeChangeAsync: System.Func3<Boolean, Boolean, System.Threading.Tasks.Task1<Boolean>>? = null
    var Pending: Boolean = false
        internal set

    fun SetChangeGuard(guard: System.Action3<Boolean, Boolean, ChangeRequest>) {
        BeforeChangeAsync = { next, previous ->
            val request = ChangeRequest()
            guard(next, previous, request)
            request.Result
        }
    }

    var ChangeError: System.Action1<System.Exception>? = null

    private fun AwaitGuard(previous: Boolean, complete: System.Action2<Boolean, System.Exception?>) {
        RunAsync(
            Clr.Guard(
                checkNotNull(BeforeChangeAsync),
                previous,
                Window?.Scheduler ?: ReactiveScheduler.Current,
                complete,
            )
        )
    }

    protected abstract fun UpdateCheck(theme: ShadTheme)

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        activate(root) {
            if (Pending) return@activate
            val previous = Checked
            try {
                if (BeforeChange?.invoke(!previous, previous) == false) return@activate
            } catch (ex: System.Exception) {
                val report = ChangeError ?: throw ex
                report(ex)
                return@activate
            }
            if (BeforeChangeAsync == null) {
                applyChange(!previous)
            } else {
                Pending = true
                OnParametersUpdated()
                AwaitGuard(previous) { allowed, error ->
                    Pending = false
                    if (allowed && !Disabled && Checked == previous) applyChange(!previous) else OnParametersUpdated()
                    if (error != null) ChangeError?.invoke(error)
                }
            }
        }
    }

    private fun applyChange(value: Boolean) {
        Checked = value
        val check = this as? shadcn.Checkbox
        if (check != null) check.Indeterminate = false
        OnParametersUpdated()
        CheckedChanged?.invoke(value)
    }

    protected override fun OnUnmounting() {
        Pending = false
        super.OnUnmounting()
    }

    protected final override fun Update(theme: ShadTheme) {
        ApplyControlState(RootNode, SemanticsRole.CheckBox, AriaLabel ?: Label, Checked, Value)
        HostArena.SetStateFlag(RootNode, ElementStateFlags.Loading, Pending)
        UpdateCheck(theme)
    }
}

class Toggle : ShadCheckable() {
    var Outline: Boolean = false
    var Size: Size = shadcn.Size.Default

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        super.Compose(ctx, root, d)
        MountSlot(ctx, root, d)
    }

    protected override fun UpdateCheck(theme: ShadTheme) {
        if (!HasSlot()) HostArena.SetText(RootNode, theme.caption(Label))
        val height = theme.metrics.heights.forSize(Size)
        StyleNode(RootNode) { s ->
            s.FlexRow()
                .AlignCenter()
                .JustifyCenter()
                .Height(height)
                .Padding(0f, theme.metrics.padding.forSize(Size))
                .FontSize(theme.labelSize)
                .FontWeight(theme.labelWeight)
                .BorderRadius(Math.Min(theme.controlRadius, height / 2f))
                .Color(if (Checked) theme.AccentForeground else theme.Foreground)
                .Background(
                    if (Checked) theme.Primary
                    else if (IsNodeHovered(RootNode)) theme.Muted else ColorRgba(0u, 0u, 0u, 0u)
                )
            if (Checked) s.Color(theme.PrimaryForeground)
            if (Outline) s.Border(1f, theme.Input)
            focusRing(s, theme, RootNode)
        }
    }
}

class Checkbox : ShadCheckable() {
    var Indeterminate: Boolean = false
    var ButtonAppearance: Boolean = false

    private var _box = NodeId.None
    private var _text = NodeId.None
    private var _indicator: ConditionalSlot? = null
    private var _mark: LucideIcon? = null

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        super.Compose(ctx, root, d)
        _box = CreateChild(ctx, root, "shad-checkbox-box")
        _text = MountPart(ctx, root, d, "label", if (Label.length > 0) Label else null, "shad-checkbox-label", true)
        if (HasSlot("indicator")) _indicator = NewBranch(_box, d)
        else _mark = MountPartIcon(ctx, _box, d, "mark", LucideCheck.Data, 13f)
    }

    protected override fun UpdateCheck(theme: ShadTheme) {
        if (_mark != null) {
            _mark!!.Icon = if (Indeterminate) LucideMinus.Data else LucideCheck.Data
            ShowNode(_mark!!.RootNode, Checked || Indeterminate)
        }
        _indicator?.Update(Checked || Indeterminate, GetSlot("indicator"))
        SetPartText(_text, theme.caption(Label))
        StyleNode(RootNode) { s ->
            s.FlexRow()
                .Gap(if (_text.IsNone) 0f else 9f)
                .AlignCenter()
                .Height(24f)
                .FontWeight(theme.labelWeight)
                .FontSize(theme.labelSize)
                .Color(theme.Foreground)
                .Opacity(if (Disabled) 0.5f else 1f)
        }
        ShowNode(_box, !ButtonAppearance)
        if (ButtonAppearance)
            StyleNode(RootNode) { s ->
                s.FlexRow()
                    .AlignCenter()
                    .JustifyCenter()
                    .Height(theme.metrics.heights.normal)
                    .Padding(0f, theme.metrics.padding.normal)
                    .Background(
                        if (Checked || Indeterminate) theme.Primary
                        else if (IsNodeHovered(RootNode)) theme.Accent else ColorRgba(0u, 0u, 0u, 0u)
                    )
                    .Color(if (Checked || Indeterminate) theme.PrimaryForeground else theme.Foreground)
                    .FontSize(theme.labelSize)
                    .BorderRadius(theme.controlRadius)
                    .Border(1f, theme.Border)
                focusRing(s, theme, RootNode)
            }
        else checkBoxStyle(_box, RootNode, theme, Checked || Indeterminate)
    }
}

class Switch : ShadCheckable() {
    var LeftLabel: String? = null
    var Size: Size = shadcn.Size.Default

    private var _left = NodeId.None
    private var _right = NodeId.None
    private var _track = NodeId.None
    private var _thumb = NodeId.None

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        super.Compose(ctx, root, d)
        _left = MountPart(ctx, root, d, "left-label", LeftLabel, "shad-switch-left-label")
        val labeled = !_left.IsNone || Label.length > 0 || HasSlot("label") || HasSlot()
        _track = if (labeled) CreateChild(ctx, root, "shad-switch-track") else root
        _thumb = CreateChild(ctx, _track, "shad-switch-thumb")
        MountSlot("thumb", ctx, _thumb, d)
        _right = MountPart(ctx, root, d, "label", if (Label.length > 0) Label else null, "shad-switch-label", true)
    }

    protected override fun UpdateCheck(theme: ShadTheme) {
        val m = theme.metrics
        val small = Size == shadcn.Size.Sm
        val width = if (small) 24f else m.switchWidth
        val height = if (small) 14f else m.switchHeight
        val size = if (small) 12f else m.switchThumb
        if (_track != RootNode) {
            SetPartText(_left, LeftLabel)
            SetPartText(_right, Label)
            StyleNode(RootNode) { s ->
                s.FlexRow()
                    .Gap(8f)
                    .AlignCenter()
                    .FontSize(theme.labelSize)
                    .FontWeight(theme.labelWeight)
                    .Color(theme.Foreground)
                    .Opacity(if (Disabled) 0.5f else 1f)
            }
        }
        StyleNode(_track) { s ->
            s.FlexRow()
                .AlignCenter()
                .Width(width)
                .Height(height)
                .Padding((height - size) / 2f)
                .BorderRadius(if (theme.editorial) 0f else height / 2f)
                .Background(if (Checked) theme.Primary else if (IsNodeHovered(RootNode)) theme.Ring else theme.Input)
            s.Declaration.JustifyContent = Optional<UByte>(true, ((if (Checked) 2 else 0)).toUByte())
            if (!Disabled || _track == RootNode) focusRing(s, theme, RootNode)
        }
        StyleNode(_thumb) { s ->
            s.FlexRow()
                .AlignCenter()
                .JustifyCenter()
                .Width(if (!small && theme.Style == shadcn.ShadStyle.Luma) 24f else size)
                .Height(size)
                .BorderRadius(if (theme.editorial) 0f else size / 2f)
                .BoxShadow(DefaultShadow)
                .Background(
                    if (Checked) theme.PrimaryForeground else if (theme.IsDark) theme.Foreground else theme.Background
                )
        }
    }
}
