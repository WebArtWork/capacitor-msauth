# Changesets

Every pull request that changes the plugin adds one file here with `npm run changeset`: the bump
(`minor` for features, `patch` for fixes) and one line for the changelog. On `master`, the release workflow
collects them into the "chore(release): publish" pull request. See
[changesets](https://github.com/changesets/changesets).
