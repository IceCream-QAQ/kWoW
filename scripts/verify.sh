#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
source scripts/env.sh
source scripts/package-options.sh
parse_package_options verify "$@"

common=("--disable-build-servers" "-m:1" "-p:Version=$version" "-p:ContinuousIntegrationBuild=true")
echo "Verifying kWoW $version in $feed"
dotnet restore kWoW.slnx --locked-mode "${common[@]}"
dotnet build kWoW.slnx -c Release --no-restore "${common[@]}"
dotnet tests/bin/Release/net11.0/Tests.dll
if [[ "$desktop" == true ]]; then
    dotnet tests/bin/Release/net11.0/Tests.dll --desktop
fi
for demo in counter todo postcard catalog shadcn; do
    dotnet samples/bin/Release/net11.0/Samples.dll "$demo" --headless
done
dotnet samples/bin/Release/net11.0/Samples.dll shadcn --route=/components --headless
dotnet pack kWoW.slnx -c Release --no-build "${common[@]}" -o "$feed"
python3 packaging/nuget.py check "$feed" --version "$version" --write-checksums
scripts/verify-package.sh --version "$version" --packages "$feed" ${package_source:+"$package_source"}
