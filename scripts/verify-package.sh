#!/usr/bin/env bash
# Consume the packed binaries outside the source tree, without Directory.Build.targets.
set -euo pipefail
cd "$(dirname "$0")/.."
source scripts/env.sh
source scripts/package-options.sh
parse_package_options consumer "$@"
python3 packaging/nuget.py check "$feed" --version "$version"
dotkt_version="$(dotnet msbuild src/WowUI.Kotlin/WowUI.Kotlin.csproj -getProperty:DotKtVersion -nologo -m:1)"
work="$(mktemp -d "${TMPDIR:-/tmp}/kwow-consumer.XXXXXX")"
trap 'rm -rf -- "$work"' EXIT
dependencies="${NUGET_PACKAGES:-$HOME/.nuget/packages}"
if [[ "$package_source" == --nuget-org ]]; then
    dependencies="https://api.nuget.org/v3/index.json"
    export NUGET_HTTP_CACHE_PATH="$work/http"
fi
python3 packaging/nuget.py ids > "$work/packages.txt"
readme_example() {
    unzip -p "$feed/$1.$version.nupkg" README.md |
        awk -v lang="$2" '$0 == ("```" lang) { copy=1; next } /^```/ { copy=0 } copy { print; lines++ } END { if (!lines) exit 1 }'
}
# Escape the local path for NuGet.Config, including spaces and ampersands in CI workspaces.
feed_xml="$(python3 -c 'import html,sys; print(html.escape(sys.argv[1]))' "$feed")"
cat > "$work/NuGet.Config" <<EOF
<configuration>
  <packageSources>
    <clear />
    <add key="local" value="$feed_xml" />
    <add key="dependencies" value="$dependencies" />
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
EOF
# A clean package cache prevents an earlier local build masking a broken package.
export NUGET_PACKAGES="$work/cache"
# Both consumers use the normal .NET SDK, outside the repository's global.json.
run_csharp_consumer() (
    local folder="$1" package="$2"
    mkdir "$work/$folder"
    cp "$work/$folder.cs" "$work/$folder/Program.cs"
    cd "$work/$folder"
    cat > Consumer.csproj <<EOF
<Project Sdk="Microsoft.NET.Sdk">
  <PropertyGroup>
    <TargetFramework>net11.0</TargetFramework>
    <OutputType>Exe</OutputType>
  </PropertyGroup>
  <ItemGroup>
    <PackageReference Include="$package" Version="[$version]" />
  </ItemGroup>
</Project>
EOF
    dotnet build -c Release --disable-build-servers -m:1
    dotnet bin/Release/net11.0/Consumer.dll
    if grep -Eiq '"DotKt\.(Toolchain|Sdk|Private\.Stdlib)/' obj/project.assets.json; then
        echo "Unexpected DotKt build dependency from $package" >&2
        exit 1
    fi
    grep -Fq "\"DotKt.Stdlib/$dotkt_version\"" obj/project.assets.json
    for assembly in shadcn shadcn.interop DotKt.Stdlib; do
        test -s "bin/Release/net11.0/$assembly.dll"
    done
)
readme_example WowUI.Shadcn csharp > "$work/native.cs"
# Exercise the C# inheritance boundary in addition to the README happy path.
cat >> "$work/native.cs" <<'EOF'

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
EOF
run_csharp_consumer native WowUI.Shadcn
if grep -Eiq '"WowUI\.Kotlin(\.[^"/]+)?/' "$work/native/obj/project.assets.json"; then
    echo "The native shadcn package must stay independent of the kWoW DSL" >&2
    exit 1
fi
awk '/^```csharp/ { copy=1; next } /^```/ { copy=0 } copy' docs/shadcn.md > "$work/native-docs.cs"
run_csharp_consumer native-docs WowUI.Shadcn
echo "C# WowUI.Shadcn passed with DotKt.Stdlib $dotkt_version and no kWoW DSL"

cat > "$work/binding.cs" <<'EOF'
using System;
using shadcn;
using shadcn.kwow;

var progress = new ProgressScope(12f, 48f, Variant.Default);
if (progress.percent != 25f) throw new InvalidOperationException("Kotlin property returned an incorrect percentage");
EOF
run_csharp_consumer binding WowUI.Kotlin.Shadcn
for package in WowUI.Kotlin WowUI.Shadcn; do
    grep -Fq "\"$package/$version\"" "$work/binding/obj/project.assets.json"
done
echo "C# WowUI.Kotlin.Shadcn passed with DotKt.Stdlib $dotkt_version"

cp global.json "$work/"
mkdir "$work/consumer"
cat > "$work/consumer/Consumer.csproj" <<EOF
<Project Sdk="DotKt.Sdk">
  <PropertyGroup>
    <TargetFramework>net11.0</TargetFramework>
    <OutputType>Exe</OutputType>
  </PropertyGroup>
  <ItemGroup>
    <PackageReference Include="WowUI.Kotlin.Hosting" Version="[$version]" />
  </ItemGroup>
  <ItemGroup Condition="Exists('Preferences.kt') Or Exists('Catalog.kt')">
    <PackageReference Include="WowUI.Kotlin.Shadcn" Version="[$version]" />
  </ItemGroup>
  <ItemGroup Condition="Exists('Catalog.kt')">
    <PackageReference Include="WowUI.Kotlin.AntDesign" Version="[$version]" />
    <PackageReference Include="WowUI.Kotlin.Icons" Version="[$version]" />
    <PackageReference Include="WowUI.Kotlin.Localization" Version="[$version]" />
    <PackageReference Include="WowUI.Kotlin.Router" Version="[$version]" />
  </ItemGroup>
</Project>
EOF
run_consumer() (
    cd "$work/consumer"
    dotnet build -c Release --disable-build-servers -m:1
    dotnet bin/Release/net11.0/Consumer.dll "$@" --headless
)
awk '/^```kotlin/ { copy=1; next } /^```/ { copy=0 } copy' src/README.md > "$work/consumer/Main.kt"
run_consumer
readme_example WowUI.Kotlin.Hosting kotlin > "$work/consumer/Main.kt"
readme_example WowUI.Kotlin kotlin > "$work/consumer/ClickCounter.kt"
run_consumer
# The standalone DSL example should need only Hosting and the binding package.
mv "$work/consumer/Main.kt" "$work/Counter.kt"
awk '/^```kotlin/ { copy=1; next } /^```/ && copy { exit } copy' docs/shadcn.md > "$work/consumer/Preferences.kt"
run_consumer
readme_example WowUI.Kotlin.Shadcn kotlin > "$work/consumer/Preferences.kt"
run_consumer
mv "$work/consumer/Preferences.kt" "$work/Preferences.kt"
# Replace the minimal program with the full sample app to check the optional modules.
cp samples/*.kt "$work/consumer/"
cp -R samples/catalog "$work/consumer/"
for module in AntDesign Icons Localization Router; do
    readme_example "WowUI.Kotlin.$module" kotlin > "$work/consumer/Example$module.kt"
done
run_consumer catalog --theme dark
while IFS= read -r package; do
    grep -Fq "\"$package/$version\"" "$work/consumer/obj/project.assets.json" ||
        { echo "Consumer did not restore $package $version" >&2; exit 1; }
done < "$work/packages.txt"
# Exercise the interop dependency from the NuGet package, away from project references.
dotnet "$work/consumer/bin/Release/net11.0/Consumer.dll" catalog --route=/dates --headless
dotnet "$work/consumer/bin/Release/net11.0/Consumer.dll" shadcn --dark --route=/themes --headless
dotnet "$work/consumer/bin/Release/net11.0/Consumer.dll" shadcn --route=/components/tables --headless
dotnet "$work/consumer/bin/Release/net11.0/Consumer.dll" shadcn --route=/components/overlays --headless
