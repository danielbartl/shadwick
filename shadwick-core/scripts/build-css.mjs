/*
  Builds every CSS bundle: one per entry in src/main/tailwind/entries (a skin x bundle variant), each as
  target/classes/dev/jbaby/shadwick/css/<entry>.css and, minified, <entry>.min.css, which Wicket serves in
  deployment mode. With --watch it rebuilds the unminified bundles, which Wicket serves in development mode, on every
  change under src/main/tailwind, so a running application picks the change up on reload. Not Tailwind's own --watch:
  with source(none) it watches only the entry, not the components and skins it imports.
*/
import {spawn} from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';
import {createRequire} from 'node:module';
import {fileURLToPath} from 'node:url';

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const sourceDir = path.join(root, 'src/main/tailwind');
const entriesDir = path.join(sourceDir, 'entries');
const outDir = path.join(root, 'target/classes/dev/jbaby/shadwick/css');
const watch = process.argv.includes('--watch');

// The CLI's own script, run with this Node: no shell, the same on every platform
const require = createRequire(import.meta.url);
const cliPackage = require.resolve('@tailwindcss/cli/package.json');
const bin = JSON.parse(fs.readFileSync(cliPackage, 'utf8')).bin;
const cli = path.join(path.dirname(cliPackage), typeof bin === 'string' ? bin : bin.tailwindcss);

// Nine skins produce 36 bundles. Bound compiler processes and their output listeners on smaller CI runners.
const maxProcesses = 4;
let running = 0;
const waiting = [];

async function limited(task) {
  if (running >= maxProcesses) {
    await new Promise(resolve => waiting.push(resolve));
  }
  running++;
  try {
    return await task();
  } finally {
    running--;
    waiting.shift()?.();
  }
}

// Runs the CLI once; without an output file it resolves with the CSS it prints, less the line break printing adds
function tailwind(input, output, ...flags) {
  return limited(() => new Promise((resolve, reject) => {
    const child = spawn(process.execPath, [cli, '-i', input, '-o', output ?? '-', ...flags],
        {cwd: root, stdio: ['ignore', output ? 'inherit' : 'pipe', 'pipe']});
    // The CLI reports progress on stderr, which Maven would log as errors; a failure still fails the build
    child.stderr.pipe(process.stdout);
    const chunks = [];
    child.stdout?.on('data', chunk => chunks.push(chunk));
    child.on('error', reject);
    child.on('close', code => code === 0
        ? resolve(output ? undefined : Buffer.concat(chunks).toString('utf8').replace(/\n$/, ''))
        : reject(new Error(`tailwindcss exited with ${code} for ${input}`)));
  }));
}

/*
  Lightning CSS, which the CLI minifies with, sometimes drops a rule or declaration: its duplicate-rule check keeps
  stale hashes, so the result depends on a random seed taken once per process (about 1 bundle in 400 here;
  parcel-bundler/lightningcss#1235, unfixed in 1.33.0). The plain bundles don't go through it. So every
  minified bundle is made by three separate processes and written only when all three agree.
*/
const minifyRuns = 3;
const minifyRounds = 3;

async function minify(input, output) {
  for (let round = 1; round <= minifyRounds; round++) {
    const results = await Promise.all(Array.from({length: minifyRuns}, () => tailwind(input, null, '--minify')));
    if (results.every(result => result === results[0])) {
      writeIfChanged(output, results[0]);
      return;
    }
    console.log(`${path.basename(output)}: the minified results differed (lightningcss#1235), minifying again`);
  }
  throw new Error(`${path.basename(output)}: no ${minifyRuns} minified results agreed in ${minifyRounds} rounds`);
}

// Like the CLI: an unchanged bundle keeps its file, so a running application doesn't reload it
function writeIfChanged(file, css) {
  if (!fs.existsSync(file) || fs.readFileSync(file, 'utf8') !== css) {
    fs.writeFileSync(file, css, 'utf8');
  }
}

async function build(minified) {
  const entries = fs.readdirSync(entriesDir).filter(file => file.endsWith('.css')).sort();
  if (entries.length === 0) {
    throw new Error(`No entries in ${entriesDir}`);
  }
  fs.mkdirSync(outDir, {recursive: true});
  await Promise.all(entries.flatMap(entry => {
    const input = path.join(entriesDir, entry);
    const name = path.basename(entry, '.css');
    const builds = [tailwind(input, path.join(outDir, `${name}.css`))];
    if (minified) {
      builds.push(minify(input, path.join(outDir, `${name}.min.css`)));
    }
    return builds;
  }));
}

if (!watch) {
  try {
    await build(true);
  } catch (error) {
    console.error(error.message);
    process.exit(1);
  }
} else {
  // A failed rebuild is reported and the watching goes on
  const rebuild = () => build(false).catch(error => console.error(error.message));
  await rebuild();
  let pending = null;
  fs.watch(sourceDir, {recursive: true}, () => {
    clearTimeout(pending);
    pending = setTimeout(rebuild, 50);
  });
  console.log(`Watching ${path.relative(root, sourceDir)} for changes`);
}
