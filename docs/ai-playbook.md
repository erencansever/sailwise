# AI Playbook

How AI tools are used in Sailwise — what works, what doesn't, and how every AI contribution is verified before it lands in `main`.

## Principles

1. **AI drafts, I decide.** AI output is a proposal. Nothing is merged until I have read it, understood it and can explain it.
2. **Verify with tools, not trust.** Every change must compile, pass tests and lint. "It looks right" is not verification.
3. **Give context, constraints and examples.** Most bad AI output comes from a vague prompt.
4. **Log the misses.** When AI gets something wrong, it is recorded below — those entries are the most useful part of this document.

## Tools used

| Tool | Used for |
|---|---|
| Claude (Anthropic) | Project scaffolding, code generation, refactoring, test drafting, docs |

*More tools and a side-by-side model comparison are added in Step 8.*

## Prompt patterns that work

*Filled in as the project progresses.*

## Caught & corrected

Cases where AI output was wrong or suboptimal, and how it was caught.

| # | Step | What the AI did | How it was caught | Fix |
|---|---|---|---|---|
| 1 | 0 · Setup | Set `compileSdk = 37`, but Compose BOM `2026.12.00` requires compiling against API **37.1+** | `./gradlew assembleDebug` failed with AGP's dependency-metadata check | Added `compileSdkMinor = 2`; AGP downloaded `android-37.2` automatically |

## Log

### Step 0 · Setup
- **AI:** Looked up the latest stable versions (AGP, Kotlin, Compose BOM, AndroidX) from Google Maven and Maven Central instead of relying on its training data, then generated the Gradle scaffold, version catalog, theme and welcome screen.
- **Verification:** `./gradlew assembleDebug testDebugUnitTest` passes.
- **Lesson:** Library versions in an AI's training data go stale quickly — ask it to check the live repositories, then confirm with a real build.
