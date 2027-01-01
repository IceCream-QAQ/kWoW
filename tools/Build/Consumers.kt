package kwow.build

import System.IO.Directory
import System.IO.File
import System.IO.Path
import System.Text.Encoding
import System.Text.Json.JsonDocument

private fun example(markdown: String, language: String): String {
    val lines = markdown.lines()
    val index = lines.indexOf("```$language")
    check(index >= 0) { "Missing $language example" }
    val code = lines.drop(index + 1).takeWhile { !it.startsWith("```") }
    check(code.isNotEmpty() && index + 1 + code.size < lines.size) { "Invalid $language example" }
    return code.joinToString("\n", postfix = "\n")
}

private fun xml(value: String) = System.Security.SecurityElement.Escape(value)!!

private fun consumerConfig(feed: String, dependencies: String) =
    """
    <configuration>
      <packageSources>
        <clear />
        <add key="local" value="${xml(feed)}" />
        <add key="dependencies" value="${xml(dependencies)}" />
      </packageSources>
      <packageSourceMapping>
        <packageSource key="local">
          <package pattern="WowUI.Kotlin" />
          <package pattern="WowUI.Kotlin.*" />
          <package pattern="WowUI.Shadcn" />
        </packageSource>
        <packageSource key="dependencies"><package pattern="*" /></packageSource>
      </packageSourceMapping>
    </configuration>
"""
        .trimIndent()

private class Consumers(private val plan: Options, private val work: String) {
    private val variables = mapOf("NUGET_PACKAGES" to "$work/cache", "NUGET_HTTP_CACHE_PATH" to "$work/http")
    private val binary = "bin/Release/$framework"

    private fun readme(name: String, lang: String) =
        archive(Path.Combine(plan.feed, "$name.${plan.version}.nupkg")) {
            example(Encoding.UTF8.GetString(it.bytes("README.md")), lang)
        }

    private fun launch(folder: String, vararg args: String) {
        Dotnet.run(listOf("$binary/Consumer.dll") + args, folder, variables)
    }

    private fun build(folder: String, sdk: String, references: List<String>, vararg args: String): Set<String> {
        val items =
            references.joinToString("\n") {
                """    <PackageReference Include="$it" Version="[${plan.version}]" />"""
            }
        write(
            "$folder/Consumer.csproj",
            """<Project Sdk="$sdk">
  <PropertyGroup>
    <OutputType>Exe</OutputType>
    <TargetFramework>$framework</TargetFramework>
  </PropertyGroup>
  <ItemGroup>
$items
  </ItemGroup>
</Project>
""",
        )
        Dotnet.run(listOf("build", "-c", "Release", "--disable-build-servers", "-m:1"), folder, variables)
        launch(folder, *args)
        val doc = JsonDocument.Parse(File.ReadAllText("$folder/obj/project.assets.json"))
        val libs = mutableSetOf<String>()
        try {
            for (p in doc.RootElement.GetProperty("libraries").EnumerateObject()) libs.add(p.Name)
        } finally {
            doc.Dispose()
        }
        for (name in references) check("$name/${plan.version}" in libs) { "Missing $name ${plan.version}" }
        return libs
    }

    private fun csharp(label: String, id: String, source: String) {
        val folder = "$work/$label"
        write("$folder/Program.cs", source)
        val libs = build(folder, "Microsoft.NET.Sdk", listOf(id))
        check("DotKt.Stdlib/$dotktVersion" in libs) { "Missing DotKt.Stdlib $dotktVersion" }
        check(
            libs.none {
                it.substringBefore('/').lowercase() in
                    setOf("dotkt.toolchain", "dotkt.sdk", "dotkt.private.stdlib")
            }
        ) {
            "Unexpected DotKt build dependency from $id"
        }
        for (name in listOf("shadcn", "shadcn.interop", "DotKt.Stdlib")) {
            check(System.IO.FileInfo("$folder/$binary/$name.dll").Length > 0) { "Missing $name.dll" }
        }
        if (id == "WowUI.Shadcn") {
            check(libs.none { it.startsWith("WowUI.Kotlin/") || it.startsWith("WowUI.Kotlin.") }) {
                "Native package pulled in the DSL"
            }
        } else {
            for (name in listOf("WowUI.Kotlin", "WowUI.Shadcn")) check("$name/${plan.version}" in libs)
        }
        println("C# $label passed with $id and DotKt.Stdlib $dotktVersion")
    }

    fun run() {
        // Local packages always win, even when the same version exists on the public feed.
        write("$work/NuGet.Config", consumerConfig(plan.feed, if (plan.online) nugetSource else Dotnet.packages))
        csharp("native", "WowUI.Shadcn", readme("WowUI.Shadcn", "csharp") + nativeChecks)
        csharp("native-docs", "WowUI.Shadcn", example(read("docs/shadcn.md"), "csharp"))
        csharp("binding", "WowUI.Kotlin.Shadcn", bindingCheck)

        // Only Kotlin consumers need the SDK pin. Build outside the repository's Directory.Build.targets.
        File.Copy(path("global.json"), "$work/global.json")
        val folder = "$work/consumer"
        val hosting = listOf("WowUI.Kotlin.Hosting")
        val shadcn = hosting + "WowUI.Kotlin.Shadcn"
        val sdk = "DotKt.Sdk"
        write("$folder/Main.kt", example(read("src/README.md"), "kotlin"))
        build(folder, sdk, hosting, "--headless")
        write("$folder/Main.kt", readme("WowUI.Kotlin.Hosting", "kotlin"))
        write("$folder/ClickCounter.kt", readme("WowUI.Kotlin", "kotlin"))
        build(folder, sdk, hosting, "--headless")
        File.Delete("$folder/Main.kt")
        write("$folder/Preferences.kt", example(read("docs/shadcn.md"), "kotlin"))
        build(folder, sdk, shadcn, "--headless")
        write("$folder/Preferences.kt", readme("WowUI.Kotlin.Shadcn", "kotlin"))
        build(folder, sdk, shadcn, "--headless")
        File.Delete("$folder/Preferences.kt")
        for (source in Directory.GetFiles(path("samples"), "*.kt", System.IO.SearchOption.AllDirectories)) {
            val relative = Path.GetRelativePath(path("samples"), source)
            if (Path.GetDirectoryName(relative).isNullOrEmpty() || Path.GetDirectoryName(relative) == "catalog") {
                write("$folder/$relative", File.ReadAllText(source))
            }
        }
        val extras = listOf("AntDesign", "Icons", "Localization", "Router")
        for (name in extras) write("$folder/Example$name.kt", readme("WowUI.Kotlin.$name", "kotlin"))
        val libs =
            build(
                folder,
                sdk,
                shadcn + extras.map { "WowUI.Kotlin.$it" },
                "catalog",
                "--theme",
                "dark",
                "--headless",
            )
        for (name in packages.keys) check("$name/${plan.version}" in libs) {
            "Consumer did not restore $name ${plan.version}"
        }
        launch(folder, "catalog", "--route=/dates", "--headless")
        launch(folder, "shadcn", "--dark", "--route=/themes", "--headless")
        launch(folder, "shadcn", "--route=/components/tables", "--headless")
        launch(folder, "shadcn", "--route=/components/overlays", "--headless")
        println("Kotlin isolated consumers passed for all ${packages.size} packages")
    }
}

internal fun verifyConsumers(plan: Options) = temporaryDirectory { Consumers(plan, it).run() }

private const val nativeChecks =
    """

var api = typeof(ShadComponent).Assembly;
var controls = Array.FindAll(api.GetExportedTypes(),
    t => !t.IsAbstract && t.IsSubclassOf(typeof(ShadComponent)));
if (api.GetName().Name != "shadcn" || controls.Length != 78)
    throw new InvalidOperationException("Native components must remain discoverable in shadcn.dll");
var references = api.GetReferencedAssemblies();
if (!Array.Exists(references, reference => reference.Name == "DotKt.Stdlib") ||
    Array.Exists(references, reference => reference.Name == "shadcn.impl"))
    throw new InvalidOperationException("Expected Kotlin controls exported directly from shadcn.dll");

foreach (var type in controls)
{
    using var instance = Activator.CreateInstance(type) as ShadComponent
        ?? throw new InvalidOperationException($"Cannot construct {type.Name}");
}
var palette = ShadTheme.Companion.Create(ShadStyle.Vega, ShadColor.Blue, false, ShadColor.Neutral);
var customPalette = palette.WithColor(ColorToken.Primary, palette.Background).WithRadius(6f);
if (!typeof(Variant).IsEnum || palette.Style != ShadStyle.Vega || palette.Color != ShadColor.Blue ||
    customPalette.Radius != 6f || ShadTheme.Companion.Light.Style != ShadStyle.Nova ||
    customPalette.Primary.Packed != palette.Background.Packed || palette.Primary.Packed == palette.Background.Packed)
    throw new InvalidOperationException("Kotlin theme defaults or enum representation changed");
Action<WowUI.Hosting.IWowUIBuilder> configure = builder => ShadHosting.INSTANCE.UseShadcn(builder, () => palette);
GC.KeepAlive(configure);
using var calendar = new RangeCalendar();
var selectionCount = 0;
calendar.RangeChanged = (DateOnly? start, DateOnly? end) =>
{
    if (start == null && end == DateOnly.MinValue) selectionCount++;
};
calendar.RangeChanged(null, DateOnly.MinValue);
using var panels = new ResizablePanelGroup { RestoreSize = key => key == "left" ? 42f : null };
if (selectionCount != 1 || panels.RestoreSize("left") != 42f || panels.RestoreSize("unknown") != null)
    throw new InvalidOperationException("Nullable CLR callback arguments or return value changed");

var changes = 0;
using var custom = new CustomCheck { CheckedChanged = _ => changes++ };
for (var i = 1; i <= 2; i++) {
    var root = custom.Mount(arena, NodeId.None);
    custom.BeforeChange = (next, previous) => false;
    arena.DispatchEvent(root, EventKind.Click);
    if (changes != i - 1) throw new InvalidOperationException("Guard ignored");
    custom.BeforeChange = null;
    arena.DispatchEvent(root, EventKind.Click);
    if (changes != i || custom.Checked != (i == 1) || custom.LastUpdate != custom.Checked)
        throw new InvalidOperationException("C# callbacks or virtual dispatch failed after mounting");
    custom.Unmount(arena);
}

sealed class CustomCheck : ShadCheckable
{
    public bool? LastUpdate { get; private set; }
    protected override void UpdateCheck(ShadTheme theme) => LastUpdate = Checked;
}
"""

private const val bindingCheck =
    """
using System;
using shadcn;
using shadcn.kwow;

var progress = new ProgressScope(12f, 48f, Variant.Default);
if (progress.percent != 25f) throw new InvalidOperationException("Kotlin property returned an incorrect percentage");
"""
