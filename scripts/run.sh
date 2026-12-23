#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
source scripts/env.sh
dotnet build samples/Samples.csproj -c Release --disable-build-servers -m:1 -p:RestoreLockedMode=true
exec dotnet samples/bin/Release/net11.0/Samples.dll "$@"
