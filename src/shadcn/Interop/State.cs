// The metadata-only build excludes these fields so that Kotlin can compile against
// the host types before its per-instance state classes are available.
namespace shadcn;

partial class ShadComponent { private readonly impl.ComponentState lifecycle = new(); }
