# Bundled icons

`generate.mjs` writes `../src/main/resources/dev/jbaby/shadwick/components/icons/lucide.properties` from the icons
named in `names.txt`, taken from the `lucide-static` version pinned in `package.json`. The output is checked in, so
the Maven build never installs this package.

To add an icon or move to another Lucide version:

```sh
cd shadwick-core/icons
npm ci                 # or: npm install --save-exact lucide-static@<version>
npm run generate
cd ../.. && ./mvnw -B verify
```

Keep the Lucide version in `NOTICE` in step, and record added or changed icons in `CHANGELOG.md`.
Pick a Lucide release that is at least two weeks old.
