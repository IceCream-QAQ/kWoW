#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
source scripts/env.sh
if [[ $# -gt 1 || ( $# -eq 1 && "$1" != --desktop ) ]]; then
    echo "Usage: $0 [--desktop]" >&2
    exit 2
fi
dotnet restore kWoW.slnx --locked-mode --disable-build-servers -m:1
dotnet build kWoW.slnx -c Release --no-restore --disable-build-servers -m:1
dotnet tests/bin/Release/net11.0/Tests.dll
if [[ "${1:-}" == --desktop ]]; then
    dotnet tests/bin/Release/net11.0/Tests.dll --desktop
fi
for demo in counter todo postcard catalog shadcn; do
    dotnet samples/bin/Release/net11.0/Samples.dll "$demo" --headless
done
dotnet samples/bin/Release/net11.0/Samples.dll shadcn --route=/components --headless
dotnet pack kWoW.slnx -c Release --no-build --disable-build-servers -m:1 -o artifacts/packages
scripts/verify-package.sh
