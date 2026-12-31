package checks

import WowUI.Core.ActionDisposable
import WowUI.Rendering.Gpu.GpuRenderBackend
import WowUI.Rendering.Impeller.ImpellerRenderBackend
import samples.catalog.AntCatalog
import wowui.kotlin.hosting.application

/** Opt-in: exercise actual platform text measurement, rendering and presentation. */
fun desktopGalleryChecks(renderer: String?) {
    val gallery = AntCatalog()
    val paths = gallery.destinations
    val framesPerPage = 3
    val visited = mutableListOf<String>()
    val code = application {
        when (renderer) {
            null -> Unit
            "gpu" -> gpu()
            "impeller" -> impeller()
            else -> error("Unknown renderer: $renderer")
        }
        gallery.install(builder)
        window("kWoW · Ant Design") {
            size(1184, 824)
            options { AutoExitAfterFrames = paths.size * framesPerPage }
            content { gallery }
        }
        onWindowsReady {
            val session = checkNotNull(MainWindow)
            val backend = session.Backend
            check(backend.IsNativeGpuActive) { "Native GPU required: ${backend.BackendName}" }
            val matches = if (renderer == "impeller") backend is ImpellerRenderBackend else backend is GpuRenderBackend
            check(matches) { "Expected ${renderer ?: "gpu"}, got ${backend.BackendName}" }
            val start = session.FrameStarting.subscribe {
                val index = session.RenderedFrames / framesPerPage
                if (index in paths.indices && session.RenderedFrames % framesPerPage == 0) {
                    gallery.go(paths[index])
                }
            }
            val end = session.FrameRendered.subscribe { metrics ->
                if (session.RenderedFrames % framesPerPage == 0) {
                    val path = paths[visited.size]
                    check(gallery.path == path && metrics.DrawCommands > 0)
                    session.element("demo-" + path.drop(1))
                    visited.add(path)
                    println("$path  ${metrics.DrawCommands} draw commands")
                }
            }
            gallery.AddDisposable(ActionDisposable {
                start.close()
                end.close()
            })
        }
    }
    check(code == 0 && visited == paths) { "GPU check failed: $code, visited $visited" }
}
