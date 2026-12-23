#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
source scripts/env.sh
dotnet restore kWoW.slnx --locked-mode --disable-build-servers -m:1
dotnet build kWoW.slnx -c Release --no-restore --disable-build-servers -m:1
dotnet tests/bin/Release/net11.0/Tests.dll
for demo in counter todo postcard catalog; do
    dotnet samples/bin/Release/net11.0/Samples.dll "$demo" --headless
done
dotnet pack kWoW.slnx -c Release --no-build --disable-build-servers -m:1 -o artifacts/packages
scripts/verify-package.sh
