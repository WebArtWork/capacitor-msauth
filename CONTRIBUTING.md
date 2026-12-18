# Contributing

Every change reaches npm the same way: a pull request, CI, a release pull request, a release. Apps that use the
plugin then find each change in `CHANGELOG.md` and in the GitHub Release, with a link to the pull request that
made it.

## The flow

1. **Branch** from `master` (`fix/ios-logout`, `feat/android-claims`). Never work on `main`: it is the branch
   of the upstream pull request.
2. **Change and test.** `npm run build`, `npm run lint`, `npm run verify:android`; iOS builds in CI on our Mac.
3. **Add a changeset:** `npm run changeset`, pick the bump, write the summary (see below). Commit the file it
   creates in `.changeset/` with the change. A pull request that releases nothing (CI, docs, tooling) gets
   `npx changeset --empty` instead, or nothing if it does not touch the published files.
4. **Open the pull request** and fill in the template: what changes for apps, platforms, migration, testing.
   The title is a conventional commit (`fix(ios): resolve logout when the account was removed`).
5. **CI** builds Android, iOS and web, runs the unit tests and lint, checks that a changeset is there and shows
   it in the run summary. A preview package from pkg.pr.new lets an app try the change before the release, and
   a release dry run runs npm's publish checks on what the release would publish.
6. **Review and merge** (squash). Codex reviews every pull request; a developer approves and merges. The
   changeset now waits on `master`.
7. **Release pull request.** The Release workflow opens or updates `chore(release): publish
   @wawjs/capacitor-msauth`. It bumps the version and writes `CHANGELOG.md` from every waiting changeset, each
   entry with its pull request link and author. Several merged pull requests go into one release.
8. **Release.** Merging the release pull request publishes the new version to npm (trusted publishing, with
   provenance), tags it (`v9.1.0`) and creates the GitHub Release with the same notes.

## Choosing the bump

The major version follows Capacitor (9.x for Capacitor 9), so a pull request never picks `major` on its own.

- `patch`: a fix, nothing new to learn.
- `minor`: a new option, method or platform support that apps can use.
- `major`: only together with the next Capacitor major. Describe the migration in `BREAKING.md` as well.

## Writing the summary

The summary is the changelog entry apps read. Write it for them, not for reviewers:

- Say what changes for the app, in one or two sentences, starting with the platform when only one is
  affected: `iOS: logout(...) resolves when the account was already removed.`
- Name options, methods and error codes in backticks.
- Say what apps must do, if anything.
- No internal details (class names, refactors) unless they matter to apps.

The changelog adds the pull request link and the author by itself.

## Before the first release from GitHub

The Release workflow publishes with npm trusted publishing, so no npm token is stored in GitHub. The package
must trust the workflow once (`npm trust github`, or the package settings on npmjs.com): repository
`WebArtWork/capacitor-msauth`, workflow `release.yml`.
