#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
source scripts/env.sh
desktop=false
package_source=""
for option in "$@"; do
    case "$option" in
        --desktop) desktop=true ;;
        --nuget-org) package_source=--nuget-org ;;
        *) echo "Usage: $0 [--desktop] [--nuget-org]" >&2; exit 2 ;;
    esac
done
dotnet restore kWoW.slnx --locked-mode --disable-build-servers -m:1
dotnet build kWoW.slnx -c Release --no-restore --disable-build-servers -m:1
dotnet tests/bin/Release/net11.0/Tests.dll
if [[ "$desktop" == true ]]; then
    dotnet tests/bin/Release/net11.0/Tests.dll --desktop
fi
for demo in counter todo postcard catalog shadcn; do
    dotnet samples/bin/Release/net11.0/Samples.dll "$demo" --headless
done
dotnet samples/bin/Release/net11.0/Samples.dll shadcn --route=/components --headless
dotnet pack kWoW.slnx -c Release --no-build --disable-build-servers -m:1 -o artifacts/packages
scripts/verify-package.sh ${package_source:+"$package_source"}
