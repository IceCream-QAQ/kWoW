# Shared by the build and the standalone consumer check. Source from the repo root.
parse_package_options() {
    local caller="$1" value="" output=""
    shift
    desktop=false
    package_source=""
    while [[ $# -gt 0 ]]; do
        case "$1" in
            --desktop) [[ "$caller" == verify ]] || return 2; desktop=true ;;
            --nuget-org) package_source=--nuget-org ;;
            --version|--packages)
                if [[ $# -lt 2 || -z "$2" || "$2" == --* ]]; then
                    echo "Missing value for $1" >&2
                    return 2
                fi
                if [[ "$1" == --version ]]; then value="$2"; else output="$2"; fi
                shift ;;
            *) echo "Unknown option $1. Use --version VERSION, --packages DIR or --nuget-org." >&2; return 2 ;;
        esac
        shift
    done
    if [[ -n "$value" ]]; then
        version="$(python3 packaging/nuget.py version --version "$value")"
        feed="${output:-artifacts/releases/$version}"
    else
        version="$(python3 packaging/nuget.py version)"
        feed="${output:-artifacts/packages}"
    fi
    if [[ "$feed" != /* ]]; then feed="$PWD/$feed"; fi
}
