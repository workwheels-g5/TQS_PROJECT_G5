# Contributing

Short guide for the G5 team. Full quality rules: [QA Manual](docs/qa-manual/qa-manual.md).

## Workflow

1. Pick a story in the Jira sprint (`SCRUM-n`), assign it to yourself, move it to *In Progress*.
2. Branch from an up-to-date `dev`:
   ```bash
   git switch dev && git pull
   git switch -c feature/SCRUM-12-reserve-scooter
   ```
3. Commit small and often; every message starts with the key: `SCRUM-12 add reservation expiry`.
4. Push and open a PR **into `dev`** titled `SCRUM-12 Reserve a scooter` (`gh pr create --base dev`); fill in the template. Move the story to *In Review*.
5. Another member reviews. Merge (squash) only with an approval and green CI. Delete the branch.

### Branches

| Branch | Purpose | How changes get in |
|---|---|---|
| `main` | Stable, released code; what is deployed and delivered at each checkpoint | PR from `dev` only, at the end of an iteration (title `Release I<n>`), merge commit |
| `dev` | Integration of finished stories | PR from `feature/...`, `fix/...`, `docs/...`, `chore/...` |

Both branches are protected: no direct pushes, 1 approval, backend and frontend CI checks green, conversations resolved.

Other prefixes: `fix/SCRUM-n-...`, `docs/SCRUM-n-...`, `chore/SCRUM-n-...`.

## Code style

- **Java:** Google Java Style-like, 4-space indent, 120 columns. Packages by feature. Constructor injection. Records for DTOs. No field injection, no `System.out`.
- **REST:** plural nouns (`/api/hubs/{id}/vehicles`), JSON, correct status codes (201 on create, 404, 409 on business-rule conflict, 422 on validation).
- **TypeScript/React:** ESLint config in `frontend/`, function components and hooks, no `any`.
- **SQL:** Flyway migrations only, snake_case.

## Review checklist

- [ ] Does it meet the story's acceptance criteria?
- [ ] Are the required tests there (see DoD) and do they test behaviour, not implementation?
- [ ] Edge cases: empty, limit values, concurrent use (two users reserving the same scooter)?
- [ ] No secrets, no personal data, no commented-out code.
- [ ] Names are clear; no duplication that should be extracted.
- [ ] CI green, AI review findings triaged. On PRs the coverage gate is `jacoco:check` (80 % of lines and of branches, part of `./mvnw verify`). SonarCloud only analyses each release on `main`: the Team plan trial ended and the Free plan only analyses the main branch. Earlier branch analyses and SonarCloud comments on old PRs remain available.

## References

- [Google Java Style Guide](https://google.github.io/styleguide/javaguide.html)
- [Conventional Comments](https://conventionalcomments.org/) for review comments
