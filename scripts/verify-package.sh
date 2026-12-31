#!/usr/bin/env bash
# Consume the packed binaries outside the source tree, without Directory.Build.targets.
set -euo pipefail
cd "$(dirname "$0")/.."
source scripts/env.sh
feed="$PWD/artifacts/packages"
version="$(dotnet msbuild src/WowUI.Kotlin/WowUI.Kotlin.csproj -getProperty:Version -nologo -m:1)"
dotkt_version="$(dotnet msbuild src/WowUI.Kotlin/WowUI.Kotlin.csproj -getProperty:DotKtVersion -nologo -m:1)"
work="$(mktemp -d "${TMPDIR:-/tmp}/kwow-consumer.XXXXXX")"
trap 'rm -rf -- "$work"' EXIT
dependencies="${NUGET_PACKAGES:-$HOME/.nuget/packages}"
if [[ $# == 1 && "$1" == --nuget-org ]]; then
    dependencies="https://api.nuget.org/v3/index.json"
    export NUGET_HTTP_CACHE_PATH="$work/http"
elif [[ $# != 0 ]]; then
    echo "Usage: $0 [--nuget-org]" >&2
    exit 2
fi
for name in "" .Hosting .AntDesign .Icons .Localization .Router; do
    test -s "$feed/evil-kt.kWoW$name.$version.nupkg"
done
for name in shadcn shadcn.kwow; do
    test -s "$feed/evil-kt.$name.$version.nupkg"
done
cat > "$work/NuGet.Config" <<EOF
<configuration>
  <packageSources>
    <clear />
    <add key="local" value="$feed" />
    <add key="dependencies" value="$dependencies" />
  </packageSources>
  <packageSourceMapping>
    <packageSource key="local">
      <package pattern="evil-kt.kWoW*" />
      <package pattern="evil-kt.shadcn*" />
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
)
awk '/^```csharp/ { copy=1; next } /^```/ { copy=0 } copy' docs/shadcn.md > "$work/native.cs"
run_csharp_consumer native evil-kt.shadcn
if grep -Eiq '"(DotKt\.[^"/]+|evil-kt\.kWoW[^"/]*|evil-kt\.shadcn\.kwow)/' "$work/native/obj/project.assets.json"; then
    echo "The native shadcn package must stay independent of Kotlin" >&2
    exit 1
fi
test ! -e "$work/native/bin/Release/net11.0/DotKt.Stdlib.dll"
echo "C# native shadcn passed without DotKt"

cat > "$work/binding.cs" <<'EOF'
using System;
using shadcn;
using shadcn.kwow;

var progress = new ProgressScope(12f, 48f, Variant.Default);
if (progress.percent != 25f) throw new InvalidOperationException("Kotlin property returned an incorrect percentage");
EOF
run_csharp_consumer binding evil-kt.shadcn.kwow
grep -Fq "\"DotKt.Stdlib/$dotkt_version\"" "$work/binding/obj/project.assets.json"
test -s "$work/binding/bin/Release/net11.0/DotKt.Stdlib.dll"
echo "C# shadcn.kwow passed with DotKt.Stdlib $dotkt_version"

cp global.json "$work/"
mkdir "$work/consumer"
cat > "$work/consumer/Consumer.csproj" <<EOF
<Project Sdk="DotKt.Sdk">
  <PropertyGroup>
    <TargetFramework>net11.0</TargetFramework>
    <OutputType>Exe</OutputType>
  </PropertyGroup>
  <ItemGroup>
    <PackageReference Include="evil-kt.kWoW.Hosting" Version="[$version]" />
  </ItemGroup>
  <ItemGroup Condition="Exists('Preferences.kt') Or Exists('Catalog.kt')">
    <PackageReference Include="evil-kt.shadcn.kwow" Version="[$version]" />
  </ItemGroup>
  <ItemGroup Condition="Exists('Catalog.kt')">
    <PackageReference Include="evil-kt.kWoW.AntDesign" Version="[$version]" />
    <PackageReference Include="evil-kt.kWoW.Icons" Version="[$version]" />
    <PackageReference Include="evil-kt.kWoW.Localization" Version="[$version]" />
    <PackageReference Include="evil-kt.kWoW.Router" Version="[$version]" />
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
# The standalone DSL example should need only Hosting and the binding package.
mv "$work/consumer/Main.kt" "$work/Counter.kt"
awk '/^```kotlin/ { copy=1; next } /^```/ && copy { exit } copy' docs/shadcn.md > "$work/consumer/Preferences.kt"
run_consumer
mv "$work/consumer/Preferences.kt" "$work/Preferences.kt"
# Replace the minimal program with the full sample app to check the optional modules.
cp samples/*.kt "$work/consumer/"
cp -R samples/catalog "$work/consumer/"
run_consumer catalog --renderer impeller --theme dark
# Exercise the interop dependency from the NuGet package, away from project references.
dotnet "$work/consumer/bin/Release/net11.0/Consumer.dll" catalog --engine=gpu --route=/dates --headless
dotnet "$work/consumer/bin/Release/net11.0/Consumer.dll" shadcn --dark --route=/themes --headless
dotnet "$work/consumer/bin/Release/net11.0/Consumer.dll" shadcn --route=/components/tables --headless
dotnet "$work/consumer/bin/Release/net11.0/Consumer.dll" shadcn --route=/components/overlays --headless
