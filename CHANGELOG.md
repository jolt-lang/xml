# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.0.7] - 2026-12-25

### Fixed

- `clojure.xml/parse` and `XMLStreamReader.next` throw on input libxml2 can't
  parse, as the JVM does. They used to return nil, or the elements read before
  the error, so a broken document looked like an empty one. The ex-info
  message carries libxml2's message, and its data the `:code` and `:line`.

## [0.0.6] - 2026-11-09

### Fixed

- `clojure.xml/parse` returns `:content` as a vector, and nil for an empty
  element, as JVM clojure.xml does. It returned a seq.
- Text split around an entity or a CDATA section comes back as one string,
  where each piece used to be its own. A whitespace-only run is still
  dropped.

## [0.0.5] - 2026-10-28

### Fixed

- libxml2 loads as `libxml2.so.16` on Linux. libxml2 2.14 bumped the soname to
  16 and Ubuntu 26.04 ships only that, so the native failed to load there.

## [0.0.4] - 2026-10-01

### Fixed

- libxml2 is named for Windows (#3), with the MSYS2 names (current and older)
  and the official build's. jolt reads only the running platform's
  `:jolt/native` key, so libxml2 was never found there even with the DLL on
  PATH.

## [0.0.3] - 2026-09-19

Patch release, no breaking changes.

### What's new

- Declare the `javax.xml.stream`/`org.xml.sax` shims under `:jolt/provides` in `deps.edn`. Jolt resolves class references in dependency namespaces against this table before they compile, so libraries that import `javax.xml.stream` (e.g. cognitect aws-api) now load without "No dependency provides javax.xml.stream.XMLStreamConstants" errors.
- Add `LICENSE` (Eclipse Public License 1.0).
- CI: install jolt through its own install script; `deps.edn`/`tasks` now invoke `jolt` (the CLI was renamed from `joltc` in jolt v0.5.0).

### Upgrading

Bump your dependency to `jolt-lang/xml {:git/tag "v0.0.3"}`. No API changes.

## [0.0.2] - 2026-07-12

### Added

- `clojure.data.xml` generation API: the `Element` and `CData` records,
  `element`, `cdata` and `emit-str`, matching data.xml 0.0.8 byte for byte
  against the JVM. It is plain Clojure string building, so it needs no
  libxml2.

### Fixed

- `element` drops nil content items, as data.xml 0.0.8 does.

## [0.0.1] - 2026-06-27

First tagged release. Reference as a jolt git dependency via deps.edn with :git/url and this commit's SHA.
