#!/usr/bin/env bash
# Consume the packed binaries outside the source tree, without Directory.Build.targets.
set -euo pipefail
cd "$(dirname "$0")/.."
source scripts/env.sh
feed="$PWD/artifacts/packages"
version="$(dotnet msbuild src/WowUI.Kotlin/WowUI.Kotlin.csproj -getProperty:Version -nologo -m:1)"
work="$(mktemp -d "${TMPDIR:-/tmp}/kwow-consumer.XXXXXX")"
trap 'rm -rf -- "$work"' EXIT
cache="${NUGET_PACKAGES:-$HOME/.nuget/packages}"
for name in "" .Hosting .AntDesign .Icons .Localization .Router; do
    test -s "$feed/evil-kt.kWoW$name.$version.nupkg"
done
cp global.json "$work/"
cat > "$work/NuGet.Config" <<EOF
<configuration>
  <packageSources>
    <clear />
    <add key="local" value="$feed" />
    <add key="cache" value="$cache" />
  </packageSources>
  <packageSourceMapping>
    <packageSource key="local">
      <package pattern="evil-kt.kWoW*" />
      <package pattern="evil-kt.shadcn*" />
    </packageSource>
    <packageSource key="cache"><package pattern="*" /></packageSource>
  </packageSourceMapping>
</configuration>
EOF
# A clean package cache prevents an earlier local build masking a broken package.
export NUGET_PACKAGES="$work/cache"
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
  <ItemGroup Condition="Exists('Catalog.kt')">
    <PackageReference Include="evil-kt.shadcn.kwow" Version="[$version]" />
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
# Replace the minimal program with the full sample app to check the optional modules.
cp samples/*.kt "$work/consumer/"
cp -R samples/catalog "$work/consumer/"
run_consumer catalog --renderer impeller --theme dark
# Exercise the interop dependency from the NuGet package, away from project references.
dotnet "$work/consumer/bin/Release/net11.0/Consumer.dll" catalog --engine=gpu --route=/dates --headless
dotnet "$work/consumer/bin/Release/net11.0/Consumer.dll" shadcn --dark --route=/themes --headless
dotnet "$work/consumer/bin/Release/net11.0/Consumer.dll" shadcn --route=/components/tables --headless
dotnet "$work/consumer/bin/Release/net11.0/Consumer.dll" shadcn --route=/components/overlays --headless
