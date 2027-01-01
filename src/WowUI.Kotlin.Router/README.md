# WowUI.Kotlin.Router

Add typed routes, redirects, navigation links and outlets to [kWoW](https://github.com/IceCream-QAQ/kWoW) applications with WowUI.Router.

Reference `WowUI.Kotlin.Router` in a `net11.0` project using `DotKt.Sdk/0.9.44`. Register your routes on the application builder, then put a `RouterOutlet()` in the view.

```sh
dotnet package add WowUI.Kotlin.Router --version 0.1.0-preview.2
```

```kotlin
import WowUI.Hosting.IWowUIBuilder
import wowui.kotlin.*
import wowui.kotlin.router.*

fun installNotes(builder: IWowUIBuilder) {
    builder.router {
        redirect("/", "/notes/1")
        route("/notes/:id:int") { ctx ->
            view { Text(ctx.Params.GetString("id", "")) }
        }
        fallback { view { Text("Page not found") } }
    }
}
```

Call `RouterLink("Next", "/notes/2")` in a UI block to navigate. See the [routing example](https://github.com/IceCream-QAQ/kWoW/blob/master/docs/guide.md).
