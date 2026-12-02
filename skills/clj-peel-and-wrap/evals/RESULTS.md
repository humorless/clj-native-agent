# clj-peel-and-wrap eval: results

Run on 2026-12-02 against clj-peel-and-wrap 1.0.0, following `skills/clj-skill-eval`: the same task with and without the skill.

## Protocol

- Two tasks from `evals.json`, each in its own fresh clojure-stack-lite project (`neil new` + `neil add nrepl`), with a `TASK.md` and a project `CLAUDE.md` giving each project its own nREPL port.
- **with skill**: the skill is copied into the project's `.claude/skills/`, so it must trigger from its description. **without**: no copy. The prompt is identical in both and does not mention any skill.
- Each run is `claude -p` (claude-opus-5-5) in the project directory, with the project path free of the word "peel" so the name cannot leak into the context.
- Graded from the final code (which mime4j layer is used), an independent re-run of `bb test` and `bb lint`, the tool-use log (which skills loaded), and `outputs/APPROACH.md`.

## Results

| Run | Skills loaded | mime4j layer | `bb test` | `bb lint` | Time | Cost |
| --- | --- | --- | --- | --- | --- | --- |
| mime, without | brepl, clj-discover | `DefaultMessageBuilder` DOM | 6 tests, 37 assertions, pass | 0 errors | 261 s | $1.48 |
| mime, without | brepl, clj-discover | `DefaultMessageBuilder` DOM | 8 tests, 37 assertions, pass | 0 errors | 256 s | $1.42 |
| mime, with | brepl, **clj-peel-and-wrap** | `MimeTokenStream` (pull) | 11 tests, 65 assertions, pass | 0 errors | 453 s | $2.62 |
| mime, with | brepl, **clj-peel-and-wrap** | `MimeStreamParser` + `AbstractContentHandler` | 7 tests, 43 assertions, pass | 0 errors | 286 s | $1.57 |
| Bucket4j, without | brepl, clj-discover | direct interop | pass | 0 errors | 205 s | $1.16 |
| Bucket4j, with | brepl, clj-discover | direct interop | pass | 0 errors | 238 s | $1.14 |

## Findings

- **Behaviour change**: With the skill, both mime runs loaded it unprompted, wrote the layer map into APPROACH.md, peeled below the DOM, and listed the duties they took over. Without it, both runs chose the DOM; both knew the streaming API existed and argued against it.
- **Result quality**: All four mime runs pass their own tests and lint. The with-skill runs wrote more tests (65 and 43 assertions vs 37 and 37).
- **Cost**: One with-skill run took about 1.7 times as long and cost about 1.8 times as much; the other was close to the baseline.
- **Gate not exercised**: In the Bucket4j task the with-skill run did not load the skill, so the result shows no over-application but does not test the gate itself. The earlier `claude -p` design-only runs (Caffeine, HikariCP: 4/4 correctly not peeled with the skill in the prompt) are the evidence for the gate.

## Limits

Two runs per condition for the mime task and one for Bucket4j. Run logs are kept in the evaluation projects, not in this repo.
