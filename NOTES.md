# TapBook project notes

The root Maven project is the JDK 21-targeted TapBook text-menu booking
application. Run instructions and behavior are in README.md and SETUP.md.

Implementation constraints: use `Scanner` for console interaction; use only
fixed arrays with one counter per application record array; persist records as
documented pipe-delimited `.txt` files; use no external runtime dependencies.
`User` and `Service` hierarchies demonstrate inheritance and polymorphism.

The original web/API prototype is no longer the root application. The
untracked nested `AI-marketing\` project is separate from this root build.
