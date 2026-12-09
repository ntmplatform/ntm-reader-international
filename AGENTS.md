# Project instructions for AI coding agents

## Scope and source of truth
- Work only in this project under the current Google Drive folder `TEXT TO AUDIO/NTM Reader International`. The source project `../KRASIMIRA` is read-only. Do not use the former `Desktop/TEXT TO AUDIO` location; its absolute paths in older documents are obsolete. Resolve other project paths relative to this project.
- At the start of every session read `../PROMPT_NTM_INTERNATIONAL.md`, `../PLAN_MULTILINGUAL.md`, `HANDOFF.txt` and these instructions. Inspect the actual files, recent changes, logs and Git status, if available. The handoff can be stale; do not overwrite or discard unrecorded work.
- Changes by another person or agent may still be syncing. Avoid concurrent edits of the same files; do not assume that a missing log entry means the work was not done. Preserve existing work and verify the current state before continuing.

## Mandatory progress and test log
`HANDOFF.txt` is the canonical shared progress log. Keep existing entries and append timestamped checkpoints using Europe/Sofia time. Write a checkpoint immediately after each completed requirement or meaningful subtask and immediately after each test or build result, including failures and blocked or skipped checks. For long-running work add a checkpoint at least every 15 minutes when the agent has control and before starting a long operation. Update it before ending a session, handing off, or whenever approaching a known interruption. An unexpected interruption cannot be predicted, so keep checkpoints small and frequent.

Each checkpoint must include:
1. Date/time, agent and environment; task identifier from the prompt (e.g. A1, B2, G).
2. Status: NOT STARTED / IN PROGRESS / IMPLEMENTED, NOT VERIFIED / TESTED / BLOCKED. Mark a point complete only when its acceptance criteria are met and the necessary tests pass. Do not infer completion from a file name or a successful compilation alone.
3. What changed and the exact relative file paths; include Git commit/hash and dirty status when available. Never put secrets, private keys, passwords, API keys or personal book content into the log.
4. Exact commands and environment for tests/builds, result, relevant test counts and failures, time and location of durable logs or reports. If not run, state why. Do not describe an earlier test as proof for later changes.
5. Remaining work, known defects, risks, dependencies, open decisions and the precise next action. Identify incomplete/unverified translations, licenses and release artifacts honestly.

When a task is interrupted mid-change, record what is partially edited and how to resume without losing it. Preserve raw reports where practical outside temporary caches; link paths in the handoff. Do not claim a test, legal clearance, source publication, device run or build succeeded without direct evidence. Validate sync has completed before concluding the handoff is saved.

## Requirements and testing
- The user explicitly moved the workspace to Google Drive. This overrides old Desktop paths in historical prompts and scripts. Check build scripts and environment-specific SDK/NDK paths before executing or changing them.
- Continue incrementally from the actual current state. Run relevant tests after changes, and the full checks in the original prompt when the environment permits. Distinguish an unavailable emulator, SDK, network, credentials or signing setup from a failed test.
- Follow the licensing constraints in the task and document unresolved or contradictory license issues as blockers; do not declare a voice or component cleared without supporting evidence. Do not publish, sign releases, or disclose secrets without the owner's explicit instruction.
