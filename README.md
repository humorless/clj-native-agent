# clj-native-agent: AI-Native Skills for Clojure Development

A collection of specialized Claude Code skills that help AI agents write, debug, and refactor Clojure code efficiently. These skills address the unique challenges of writing and maintaining Clojure in an AI-driven workflow.

> **Version 2.2.0** — the clj-refactor description now states when to use the skill, so an agent has a sign of when to load it. See [CHANGELOG](#changelog).

## Why These Skills?

These skills **change how Claude approaches Clojure development** — they're not just informational guides, but behavioral redirects validated through real-world testing.

**The Problem:** Without these skills, Claude falls into inefficient patterns:

- **API exploration**: Trial-and-error instead of systematic discovery
- **Debugging**: Adding println/logging statements instead of interactive inspection
- **Code modification**: Whitespace-fragile text matching instead of structural replacement
- **Code design**: Accepting as-is instead of separating concerns
- **Java interop**: Building a library's typed object model, then converting it back into maps

**The Solution:** Structured skills that leverage Clojure's nature as a data-driven, structural language:

- **clj-discover** redirects from random exploration → systematic API discovery
- **clj-debug** redirects from logging statements → REPL-based inspection
- **clj-replace** redirects from text-based matching → structural S-expression comparison
- **clj-refactor** redirects from accepting code as-is → separating mechanism and policy
- **clj-peel-and-wrap** redirects from wrapping a library's top-level abstraction → peeling to the layer where data is still plain

## Background & Motivation

For a deeper dive into the thinking behind clj-native-agent, see ["Agent Skills for Clojure Development"](https://humorless.github.io/posts-output/agent-skill).

## Available Skills

### clj-discover

**Instead of** trial-and-error exploration, systematically discover the right API. This skill:

- Looks up documentation and source for Clojure functions and macros via `brepl`
- Searches for Clojure wrapper libraries before falling back to Java classes
- Gathers sufficient API context before implementation to prevent bugs

Use `/clj-discover` when encountering unfamiliar Clojure functions, macros, Java classes, or any API you're not completely confident about.

### clj-debug

**Instead of** adding debug logs, use interactive REPL inspection. This skill:

- Inspects state and traces execution directly in the REPL without modifying code
- Tests hypotheses interactively for faster iteration
- Integrates with `brepl` for seamless debugging

Use `/clj-debug` when encountering bugs, test failures, or unexpected behavior. Load this **before** adding log statements or modifying code for debugging purposes.

### clj-replace

**Instead of** whitespace-fragile text matching, use structural S-expression comparison. This skill:

- Matches based on code structure (S-expressions) instead of literal text
- Succeeds regardless of formatting differences (indentation, line breaks, spacing)
- Preserves the original file's formatting while replacing matched nodes
- Provides detailed error reporting when matches are ambiguous

Use `/clj-replace` when Claude Code's `str_replace` fails due to formatting differences, or when you need reliable structural replacement of Clojure code.

### clj-refactor

**Instead of** accepting code as-is, identify opportunities to improve design. This skill:

- Scans for mechanism-policy coupling that reduces maintainability
- Suggests refactoring patterns that separate concerns
- Guides toward more flexible and testable code

Use `/clj-refactor` when a shared function is about to gain a flag or special case for one caller, when code is being copy-pasted and tweaked, or to review code structure.

### clj-peel-and-wrap

**Instead of** importing a Java library's abstractions and converting its object model back into data, peel down to the layer that matters. This skill:

- Gates on observable impedance-mismatch signals, so small configuration APIs stay as direct interop
- Finds the peel line: the highest layer whose output is already plain (parser callbacks, tokens, raw records)
- Lists the duties of the dropped layers (unescaping, decoding, time zones) so none is lost silently
- Wraps the kept layer in a tiny API over plain data, with no library types leaking out

Use `/clj-peel-and-wrap` when Clojure code is about to use a Java library, especially a parser, file format, or protocol client whose builder returns a deep typed object model.

### clj-skill-eval

**For skill authors:** Validate that skills actually change behavior through rigorous testing. This meta-skill:

- Creates isolated test projects (with/without skills) running identical tasks in parallel
- Designs realistic development scenarios that showcase skill value
- Measures behavioral differences: code quality, exploration patterns, debugging approach
- Provides quantitative metrics (tokens, time, pass rates) and qualitative analysis

Use `/clj-skill-eval` when you've created or modified a Clojure skill and want to validate its effectiveness. This prevents vague claims and ensures skills measurably improve development outcomes. **Not for everyday development.**

## Installation

Install via npx:

```bash
npx skills install humorless/clj-native-agent
```

This installs all six skills: `clj-discover`, `clj-debug`, `clj-replace`, `clj-refactor`, `clj-peel-and-wrap`, and `clj-skill-eval`.

## Quick Start

### 1. Install Optional Dependencies (Recommended)

For full REPL-based debugging, install brepl:

```bash
npm install -g brepl
```

### 2. Start nREPL (If Using Runtime Inspection)

Start an nREPL server before your Claude Code session:

```bash
# Clojure project
clj -M:nrepl

# Babashka project
bb nrepl-server 1667
```

Claude will auto-detect `.nrepl-port` and use it automatically.

### 3. Use the Skills

In Claude Code:

```text
/clj-discover                              # Understand unfamiliar APIs
/clj-debug                                 # Debug without modifying code
/clj-replace file.clj "old" "new"         # Structural replacement (format-insensitive)
/clj-refactor                              # Improve code design
/clj-peel-and-wrap                         # Shape a wrapper around a Java library
```

## How They Work Together

**Typical workflow:**

1. Use `/clj-discover` to understand unfamiliar dependencies
2. Use `/clj-peel-and-wrap` when no Clojure wrapper fits and you must wrap a Java library yourself
3. Use `/clj-debug` if behavior doesn't match expectations
4. Use `/clj-refactor` to improve design during refactoring
5. Use `/clj-replace` when modifying code after formatting changes

## Validation

These skills have been validated through real-world evaluation using the `clj-skill-eval` framework:

- **clj-discover**: Systematically finds correct APIs instead of trial-and-error (100% vs 0% on discovery tasks)
- **clj-debug**: Uses REPL inspection instead of adding logs (100% vs 50% on debugging tasks)
- **clj-replace**: Handles format changes that str_replace fails on (100% vs 50% on refactoring tasks)
- **clj-peel-and-wrap**: Peels below the library's DOM on a mime4j integration task, loaded from its description alone (2/2 vs 0/2), with all runs passing their tests ([results](./skills/clj-peel-and-wrap/evals/RESULTS.md))

Each skill demonstrably changes how Claude approaches Clojure development, not just providing information.

## Design Philosophy

These skills follow key principles:

- **Structural, Not Textual**: Leverage Clojure's nature as code-as-data
- **Precision Over Breadth**: Extract exactly what's needed, not entire files
- **Optional Dependencies**: Core functionality works standalone; extras enhance capability
- **AI-Friendly**: Structured output, consistent interfaces, reduced context overhead

## Changelog

### 2.2.0 Release (2026-12-23)

- **clj-refactor**: [v1.1.0](./skills/clj-refactor/CHANGELOG.md)
  - The description states trigger conditions instead of summarizing what the skill does; the instructions are unchanged apart from an added title
  - The effect on automatic triggering has not been tested yet
- clj-debug, clj-discover, clj-replace, clj-peel-and-wrap, clj-skill-eval: unchanged

### 2.1.0 Release (2026-12-02)

- **clj-peel-and-wrap**: [v1.0.0](./skills/clj-peel-and-wrap/CHANGELOG.md) (new)
  - Gate on impedance mismatch, then a five-step recipe to peel a Java library to the layer where data is still plain and wrap it over plain data
  - Tested ical4j example
- **clj-discover**: [v1.1.0](./skills/clj-discover/CHANGELOG.md)
  - Points to clj-peel-and-wrap when no Clojure wrapper fits
- clj-debug, clj-replace, clj-refactor, clj-skill-eval: unchanged

### 2.0.0 Release (2026-11-19)

- **clj-replace**: [v2.0.0](./skills/clj-replace/CHANGELOG.md) (breaking)
  - Forms are compared ignoring layout only (whitespace, indentation, line breaks, commas); a different spelling, metadata, `#_` form or comment no longer matches
  - New exit code 4 (near match) prints the file's exact text to retry with
  - old-string and new-string must each be one form (new-string may be blank to delete)
  - Fixes forms with `#()` or `##NaN` never matching (#3) and a crash on `#_` old-strings
  - Regression suite (`bb test`) and corpus property test (`bb corpus`)
- clj-debug, clj-discover, clj-refactor, clj-skill-eval: unchanged (1.0.0)

### 1.0.0 Release (2026-05-29)

All skills are now at version 1.0.0! Here's what's included:

- **clj-debug**: [v1.0.0](./skills/clj-debug/CHANGELOG.md)
  - ✨ **Major improvement**: Enhanced inline def pattern with Graphviz DOT workflow visualization
  - Better alignment with Borkdude's debugging approach
  - Discovery narrative flows from data observation to hypothesis
  - Explicit 3-step workflow emphasizing REPL verification before source modification
  - Evaluated against real-world debugging scenarios

- **clj-discover**: [v1.0.0](./skills/clj-discover/CHANGELOG.md)
  - Initial release: Systematic API discovery and exploration

- **clj-replace**: [v1.0.0](./skills/clj-replace/CHANGELOG.md)
  - Initial release: Structural S-expression matching and replacement

- **clj-refactor**: [v1.0.0](./skills/clj-refactor/CHANGELOG.md)
  - Initial release: Mechanism-policy separation opportunities

- **clj-skill-eval**: [v1.0.0](./skills/clj-skill-eval/CHANGELOG.md)
  - Initial release: Rigorous skill validation framework

For detailed changes in each skill, see the individual CHANGELOG.md files in the skills/ directory.

## Credits

- **brepl** by [@licht1stein](https://github.com/licht1stein) — <https://github.com/licht1stein/brepl>
- **rewrite-clj** for structural Clojure parsing — <https://github.com/clj-commons/rewrite-clj>
- **Peel and wrap** by Arne Brasseur, the idea behind clj-peel-and-wrap:

  > Much of Clojure development is peeling back layers and layers of Java libraries to get to the bit that actually matters, then wrapping that in a tiny API layer over plain data.

- **Improve your code by separating mechanism from policy** by Arne Brasseur — <https://lambdaisland.com/blog/2022-03-10-mechanism-vs-policy>
- **"One Year of LLM Usage with Clojure"** by Ivan Willig — <https://www.iwillig.me/blog/one-year-of-llm-usage-with-clojure/#skills-prompts-and-opencode>
- **Inline def debugging** by Michiel Borkent — <https://blog.michielborkent.nl/inline-def-debugging.html>

## License

[MIT](LICENSE) © 2026 Laurence Chen
