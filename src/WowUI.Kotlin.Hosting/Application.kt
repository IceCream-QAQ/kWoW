package wowui.kotlin.hosting

import WowUI.Core.WowComponent
import WowUI.Desktop.WowUIDesktopApplication
import WowUI.Desktop.WowUIDesktopApplicationBuilder
import WowUI.Desktop.WowUIDesktopOptions
import WowUI.Desktop.WowUIDesktopSession
import WowUI.Desktop.WowUIWindowOpenOptions
import wowui.kotlin.enableKotlinLayouts

@DslMarker
annotation class AppDsl

@AppDsl
class WindowScope internal constructor(private val title: String) {
    private val edits = mutableListOf<WowUIDesktopOptions.() -> Unit>()
    private var factory: (() -> WowComponent)? = null

    fun size(width: Int, height: Int) {
        require(width > 0 && height > 0) { "Window dimensions must be positive" }
        options {
            Width = width
            Height = height
        }
    }

    fun minSize(width: Int, height: Int) {
        require(width >= 0 && height >= 0)
        options {
            MinWidth = width.toFloat()
            MinHeight = height.toFloat()
        }
    }

    fun options(configure: WowUIDesktopOptions.() -> Unit) {
        edits.add(configure)
    }

    fun content(root: () -> WowComponent) {
        check(factory == null) { "Only one content block is allowed per window" }
        factory = root
    }

    internal fun configure(window: WowUIDesktopOptions) {
        window.Title = title
        for (edit in edits) window.edit()
    }

    internal fun validate() = checkNotNull(factory) { "Missing content for $title" }

    internal fun create(): WowComponent = validate().invoke()
}

@AppDsl
class ApplicationScope internal constructor(val builder: WowUIDesktopApplicationBuilder) {
    private val windows = mutableListOf<WindowScope>()

    init {
        // WowUI's stretching replaces all root inline styles on every viewport sync.
        builder.Window.StretchRootToWindow = false
    }

    fun window(title: String, configure: WindowScope.() -> Unit) {
        val window = WindowScope(title).apply(configure)
        window.validate()
        windows.add(window)
    }

    internal fun run(): Int {
        check(windows.isNotEmpty()) { "Missing main window" }
        val main = windows.first()
        main.configure(builder.Window)
        val app = builder.Build()
        try {
            val registration = app.Windows.WindowOpened.subscribe { it.Arena.enableKotlinLayouts() }
            try {
                return app.Run { session ->
                    session.Mount(main.create(), true)
                    for (window in windows.drop(1)) {
                        val options = WowUIWindowOpenOptions()
                        options.ConfigureOptions = { window.configure(it) }
                        // Construct secondary views inside their own scheduler's scope.
                        app.Windows.OpenWindow({ _ -> window.create() }, options)
                    }
                    session.Run()
                }
            } finally {
                registration.close()
            }
        } finally {
            app.Dispose()
        }
    }
}

fun application(args: Array<String> = emptyArray(), configure: ApplicationScope.() -> Unit): Int =
    ApplicationScope(WowUIDesktopApplication.CreateBuilder(args)).apply(configure).run()

/** Exercise the real desktop session, renderer pipeline and input without a native window. */
fun headless(root: WowComponent, width: Int = 640, height: Int = 480,
             configure: WowUIDesktopApplicationBuilder.() -> Unit = {},
             test: WowUIDesktopSession.() -> Unit) {
    require(width > 0 && height > 0)
    val builder = WowUIDesktopApplication.CreateSlimBuilder(emptyArray())
    builder.Window.StretchRootToWindow = false
    builder.configure()
    builder.Window.Width = width
    builder.Window.Height = height
    builder.Window.Headless = true
    val app = builder.Build()
    try {
        check(app.Options.Headless) { "Headless was overridden by host configuration" }
        val session = app.CreateSession()
        try {
            session.Arena.enableKotlinLayouts()
            session.Mount(root, true)
            session.RenderFrame(0.0)
            session.test()
        } finally {
            session.Dispose()
        }
    } finally {
        app.Dispose()
    }
}
