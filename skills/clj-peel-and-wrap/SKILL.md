---
name: clj-peel-and-wrap
version: 1.0.0
description: Use when Clojure code is about to use a Java library (interop, import, reify, proxy), especially a parser, file/document format, or protocol client whose entry point is a builder or facade that returns a deep typed object model the Clojure side would then convert back into maps.
---

# Peel and Wrap

## Overview

> Much of Clojure development is peeling back layers and layers of Java libraries to get to the bit that actually matters, then wrapping that in a tiny API layer over plain data. (Arne Brasseur)

**Use the implementation, not necessarily the abstraction.** A Java library is a stack of layers. The top layers turn data into types. Peel down to the layer where the data has not yet become types, keep that layer, drop everything above it, and rewrite the dropped part as a thin Clojure API over plain data. You keep the library's hard-won work and keep its types out of your system.

## When to Use: Gate First

Peel only when there is **impedance mismatch** between the library and the data you want. Check these observable signals:

| Signal | Peel? |
| --- | --- |
| Entry point builds a typed object graph (Builder, Document, Message, Workbook, Calendar) and you want maps | Yes |
| Your plan includes a generic walker that turns the graph back into `{:name :value ...}` | Yes, strongly: that shape exists one layer down |
| One malformed field makes the top-level build throw for the whole input | Yes |
| Push-style callbacks, mutable iterators, or closeable handles under the convenient API | Yes, wrap with a reducible |
| Small configuration or builder API returning one service object (Caffeine, HikariCP, an HTTP client) | No: plain interop in one function |
| Values already are data (java.time, UUID, String) | No |
| A maintained Clojure wrapper already peels it (cheshire, data.csv, next.jdbc) | No: use the wrapper |

If no "Yes" row applies, write direct interop and stop here.

## The Recipe

1. **Map the layers**, top to bottom. Read the source of the top-level entry point and see what it calls. A typical stack: facade/builder → object model and factories → parser or tokenizer with a handler/callback interface → bytes. Concrete parser classes (`*Impl`, `*Parser`, `*Reader`, `*Walk`) and callback interfaces (`ContentHandler`, SAX `DefaultHandler`, visitors) mark the peel line.
2. **Choose the peel line:** the highest layer whose output is already plain (strings, numbers, raw records, callback arguments of primitive types). Keep the layers below it, which do the real work: tokenizing, unfolding, decoding, zip and XML plumbing.
3. **List the duties of the dropped layers.** Read the dropped classes and write the list down: unescaping, unquoting, charset or date parsing, time-zone resolution, validation, closing resources. Mark each one as:
   - **Redo** in a small pure Clojure function.
   - **Borrow** one implementation class as a function, for example a single `DateUtil` or `TimeZoneRegistry` call, without its object model.
   - **Drop**, because the caller doesn't need it.
4. **Wrap it**: implement the callback interface with `reify` (or `proxy` for an abstract class), accumulate plain maps, and expose 1-3 functions. No library type appears in a public signature or return value. For streaming or closeable sources, return an `IReduceInit` that opens and closes resources inside one `reduce`.
5. **State the decision** in your reply, and in `docs/decisions.md` if the project keeps one: which layer you kept, which you dropped, and the duty list.

## Example: ical4j

`CalendarBuilder` turns every line into a `Property` subclass, and one bad `DTSTART` throws `ParserException` for the whole file. One layer down, `CalendarParserImpl` calls a `ContentHandler` with plain strings. That is already the `{:name :params :value}` shape.

```clojure
(reify ContentHandler
  (startComponent [_ n] (push {:name n :properties [] :components []}))
  (endComponent   [_ _] (pop!))
  (startProperty  [_ n] (vreset! prop {:name (str/upper-case n) :params {}}))
  (parameter      [_ k v] (vswap! prop assoc-in [:params (str/upper-case k)] (unquote-param v)))
  (propertyValue  [_ v] (vswap! prop assoc :value v))
  (endProperty    [_ _] (add-property! @prop))
  ...)
(.parse (CalendarParserImpl.) (UnfoldingReader. reader 4096) handler) ; keep: tokenizer + unfolding
```

The duties taken over are TEXT unescaping and parameter unquoting (redo), and dates (redo with java.time, on demand, returning nil on bad input). The full tested namespace is in `example-ical.clj`.

## Common Mistakes

| Mistake | Fix |
| --- | --- |
| Calling the top-level builder, then walking its graph back to maps | Go one layer down to where the maps' raw form is produced |
| Peeling a small config/builder API "for purity" | The gate said No: write plain interop |
| Peeling, then silently losing a duty (escaped text, quoted params, folded lines) | Write the step 3 duty list before coding |
| Returning a lazy seq over a closeable parser | Use `IReduceInit`, or realize the result inside `with-open` |
| A wrapper with as many functions as the Java API | Wrap only what callers need, over data |
