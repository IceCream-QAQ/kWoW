# Source from the repository root. Prefer a project-local SDK if installed.
if [[ -x .tools/dotnet/dotnet ]]; then
    export DOTNET_ROOT="$PWD/.tools/dotnet"
    export DOTNET_CLI_HOME="${DOTNET_CLI_HOME:-$PWD/.tools/home}"
    export NUGET_PACKAGES="${NUGET_PACKAGES:-$HOME/.nuget/packages}"
    export PATH="$DOTNET_ROOT:$PATH"
elif ! command -v dotnet >/dev/null && [[ -x "$HOME/.dotnet/dotnet" ]]; then
    export DOTNET_ROOT="$HOME/.dotnet"
    export PATH="$DOTNET_ROOT:$PATH"
fi
if [[ -z "${JAVA_HOME:-}" && -x /usr/libexec/java_home ]]; then
    JAVA_HOME="$(/usr/libexec/java_home -v 21)"
    export JAVA_HOME
fi
export DOTNET_CLI_USE_MSBUILD_SERVER=0
