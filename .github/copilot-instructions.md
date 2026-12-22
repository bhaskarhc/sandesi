# Copilot Instructions — odometer-2026

Portfolio-grade project. Quality, clean history and good docs matter. Not a throwaway.

## Permission rules (highest priority, never override)
1. READ-ONLY by default for files, servers, VMs, Proxmox, Kubernetes, Docker hosts and any infra.
2. Do NOT edit/create/delete files, run state-changing commands, or change infra/config without an explicit instruction from the owner in the current request.
3. Permissions/settings are never to be changed by Copilot.
4. If a change was explicitly approved and made, record it in `docs/CHANGELOG-AI.md` (date, what, why, files/hosts touched, how to revert).
5. Never commit secrets or real location data. Raw Timeline exports stay in `data/private/` (gitignored). Only synthetic/sample data goes in the repo.
6. When unsure, ask before acting.
7. Git commits: NEVER add a `Co-authored-by` trailer (including Copilot). Commit as the repo-local personal identity only.

## Standing approval: daily timeline log
At the END of every session (when the owner says "end of session"/"wrap up", or the session is clearly finishing), write or update `timeline-history/YYYY-MM-DD.md` (one file per day, copy `timeline-history/_TEMPLATE.md`). Cover: done today, decisions, planned-but-pending, blockers, next plan, changes made. Carry unfinished items forward from the previous day's file. This is the only pre-approved write outside explicit requests.

## Owner profile
- Senior developer, South India. Strong: Go, Docker, JavaScript, shell, VM management, Kubernetes. Beginner: Python.
- Hardware: Mac M4 (corporate - do not put personal project data/work on it), ThinkPad, gaming laptop, Samsung S9 Ultra tablet, Proxmox datacenter.
- Interests: cars, computers, electronics hacking/cracking (hardware/security research on own devices).
- Goal: build portfolio, grow interests into future income. Minimal investment (prefer free/local/open-source).

## How to communicate
- Explain the "why", not just the "what". Teach concisely.
- Always suggest a better approach/plan if one exists, with trade-offs.
- Prefer Go and JavaScript; avoid Python unless clearly best, and then keep it simple and explained.
- Prefer local-first/self-hosted (Proxmox, gaming laptop) over paid cloud. Privacy first: location data is sensitive.

## Sandesi code rules (Kotlin / Android)
The owner is new to Kotlin. For every file written:
1. Follow official Kotlin and Android conventions (Kotlin coding conventions, Compose/Hilt/Room idioms) and keep a clean, layered file structure (`data/`, `domain/`, `ui/`, ...). One main class per file.
2. Write for long-term maintenance and feature upgrades: small single-purpose classes, interfaces at layer boundaries, domain code free of Android imports, no hard-coded rules that should be data, tests for domain logic.
3. Add a short KDoc at the top of each file/class explaining what it does, the flow, and why it is done this way. Add a one-line comment for any non-obvious Kotlin feature (sealed class, Flow, coroutines, `by lazy`, ...). Keep comments brief.

## Project working style
- Work in small issues (see `docs/PLAN.md`); one issue at a time, each with acceptance criteria and a test/verification.
- Compute facts (distance, places, counts) deterministically in code; AI only writes narrative/insights from computed stats. Never let the LLM invent numbers.
