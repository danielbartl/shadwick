# Bundled icons

`generate.mjs` writes every icon of the `lucide-static` version pinned in `package.json` into
`../src/main/resources/dev/jbaby/shadwick/components/icons/`:

- `lucide.properties`: one `name=<shapes>` line per icon, by Lucide's current names (`icon-nodes.json`);
- `lucide-aliases.properties`: `old=current` for each old name Lucide keeps for a renamed icon. An old name's SVG must
  draw exactly what one current icon draws, or the script fails.

The output is checked in, so the Maven build never installs this package.

To move to another Lucide version:

```sh
cd shadwick-core/icons
npm install --save-exact lucide-static@<version>
npm run generate
cd ../.. && ./mvnw -B verify
```

Keep the Lucide version in `NOTICE` in step, update the counts in `IconFileTest` and `IconRegistryTest`, and record
changed or removed icons in `CHANGELOG.md`. Every name in `IconRegistryTest`'s list of earlier names must still work,
as a current or an old name. Pick a Lucide release that is at least two weeks old.
