// Shows what the next release would publish, without publishing. CI runs it after `npm run changeset:version`
// has applied the pending changesets and the package is built.
//
// When the version is not on npm yet, `npm publish --dry-run` packs the package and runs npm's publish checks,
// so a broken `files` list or package.json fails the pull request instead of the release. A version already on
// npm is skipped: the release skips it too, and npm refuses a dry run over a published version.
//
//   node scripts/release-dry-run.mjs

import { execFileSync } from 'node:child_process';
import { existsSync, readFileSync } from 'node:fs';

const npm = process.platform === 'win32' ? 'npm.cmd' : 'npm';
const run = args =>
  execFileSync(npm, args, {
    encoding: 'utf8',
    shell: process.platform === 'win32',
    stdio: ['ignore', 'pipe', 'pipe'],
  });

const pkg = JSON.parse(readFileSync('package.json', 'utf8'));
const label = `${pkg.name}@${pkg.version}`;

let published = false;
try {
  published = run(['view', label, 'version']).trim() === pkg.version;
} catch {
  // npm view fails for a version that was never published.
}

if (published) {
  console.log(`${label}: already on npm, not released`);
} else if (!existsSync('dist')) {
  console.error(`${label}: dist/ is missing; build the package first`);
  process.exit(1);
} else {
  try {
    // --ignore-scripts: the package is already built, and prepublishOnly would build it again.
    console.log(run(['publish', '--dry-run', '--ignore-scripts', '--provenance=false']));
    console.log(`${label}: would be published`);
  } catch (error) {
    console.error(`${label}: npm publish --dry-run failed`);
    console.error(String(error.stderr || error.message));
    process.exit(1);
  }
}
