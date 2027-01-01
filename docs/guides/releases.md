# Release preparation

The latest release, `dev.jbaby:shadwick:0.4.1`, is published on Maven Central, targeting Wicket 11.0.0, Java 21+
and Servlet 6.1+. The packaging/signing workflow uses Java 21; release tags are immutable (`v0.1.0`, `v0.2.0`,
`v0.3.0`, `v0.4.0`, `v0.4.1`).
Development continues on the next snapshot. The steps below apply to every release; the 0.1.0 sections record the
first release's freeze.

## 0.4.1 — 1 January 2027

The [tagged source](https://github.com/danielbartl/shadwick/tree/v0.4.1) passed the complete
[Build workflow with 22 jobs](https://github.com/danielbartl/shadwick/actions/runs/53146402612). 0.4.1 adds the siva skin
and fixes what came up while two applications moved to 0.4.0; the
[release notes](https://github.com/danielbartl/shadwick/blob/main/docs/releases/0.4.1.md) list it. The first Build run of
the prepared commit failed in `QuickParityBrowserTest`, which expected an outlined item without a background, while
siva's has the card's. The tag is on the corrected test, which changes no library file.

[Stage release](https://github.com/danielbartl/shadwick/actions/runs/53153066662), started with its new button, created
the tag and uploaded deployment `1d783ebc-ee0e-4c62-8533-3ac6de97a3c6`, which Central validated. Before publishing:

- the bundle passed `check-release.py bundle`, its payloads matched the draft release's files and `SHA256SUMS`, and both
  POMs matched the tagged source;
- the JAR (with all 40 CSS bundles) and the sources were byte-identical to a local Java 21 build of the tag. The Javadoc
  JAR differed only in two licence files of the JDK that CI's adds;
- all five signatures name key `2C2AD8BB3979FE4A4E2269241EF738AE00E644CF`, as 0.4.0's do.

The deployment was published in Central Portal, and Central served the files within minutes. The ten public Central files
(five payloads, five signatures) are byte-identical to the verified staging files. A Java 21 consumer with an empty local
repository resolved the parent and library from Central and compiled against `Skin.SIVA`, `IgnoreRepeatedClicksBehavior`
and `SwCsvExport`. The GitHub release carries the same verified files.

## 0.4.0 — 14 December 2026

The [tagged source](https://github.com/danielbartl/shadwick/tree/v0.4.0) passed the complete
[Build workflow with 15 jobs](https://github.com/danielbartl/shadwick/actions/runs/49314261036). 0.4.0 closes the gaps
the HelpDesk port found and still favours the clearer API over compatibility with 0.3.0; the
[release notes](https://github.com/danielbartl/shadwick/blob/main/docs/releases/0.4.0.md) list each break with what to
change. The first Build run of the prepared commit failed in `DocumentationBrowserTest`: axe's `link-in-text-block`
found the links in the Coming from Shadleaf guide's table cells too close in colour to the text and not underlined. The
docs stylesheet now underlines links in table cells as it does in paragraphs and lists, and the tag is on that fix,
which changes no library file.

[Stage release](https://github.com/danielbartl/shadwick/actions/runs/49328517473) uploaded deployment
`39de3607-12f6-4e73-a68b-5a65f1b7fce9`, which Central validated. Before publishing:

- all five detached signatures verified against public key `2C2AD8BB3979FE4A4E2269241EF738AE00E644CF`, fetched from
  keys.openpgp.org;
- the bundle passed `check-release.py bundle`, its payloads matched the retained reference files and `SHA256SUMS`,
  both POMs matched the tagged source, and the JAR (with all 36 CSS bundles), the sources and both POMs were
  byte-identical to a local build of the same source. The Javadoc JAR differed only where JDK 21.0.13 (CI) and 21.0.12
  (local) generate differently: nested enum constants' link labels in the indexes and two package-use pages, and the
  bundled `script.js` and `search-page.js`;
- a status-only run of Publish validated release reported `VALIDATED` with exactly the parent and library coordinates.

One publish request ([run](https://github.com/danielbartl/shadwick/actions/runs/49516390798)) was accepted, but its
ten-minute wait for `PUBLISHED` ran out while Central was still `PUBLISHING`, so the run failed. Status-only runs then
reported `PUBLISHING` and, a few minutes later, [`PUBLISHED`](https://github.com/danielbartl/shadwick/actions/runs/49518958459);
no second request was sent. Central served the files on 15 December 2026. The ten public Central files (five payloads,
five signatures) are byte-identical to the verified staging files. A Java 21 consumer with an empty local repository
resolved the parent and library from Central, compiled against `MenuItem.of(label, url)`, `MessageSource.of(label)`,
`SwLinkFilter`, `SwMessageInput`, `SwDropdownChoice`, `SwEmailField` and `ShadwickSettings`, and loaded packaged CSS. The
GitHub release carries the same verified files.

## 0.3.0 — 7 December 2026

The [tagged source](https://github.com/danielbartl/shadwick/tree/v0.3.0) passed the complete
[Build workflow with 15 jobs](https://github.com/danielbartl/shadwick/actions/runs/47785905048). 0.3.0 favours the
clearer API over compatibility with 0.2.0; the [release notes](https://github.com/danielbartl/shadwick/blob/main/docs/releases/0.3.0.md)
list each break with what to change. The first Build run of the prepared commit failed on Java 25: `ErrorPagesTest`
expected `lang="en-US"`, which holds only where the JVM's default locale is `en_US` (CI's runners default to `en`). The
test now sets its session locale, the whole JVM suite passed under a C locale locally, and the tag is on that fix.

[Stage release](https://github.com/danielbartl/shadwick/actions/runs/47796666758) uploaded deployment
`8c4311e4-1ed0-4666-982b-df759238e9a9`, which Central validated. Before publishing:

- all five detached signatures verified against public key `2C2AD8BB3979FE4A4E2269241EF738AE00E644CF`, fetched from
  keys.openpgp.org;
- the bundle passed `check-release.py bundle`, its payloads matched the retained reference files and `SHA256SUMS`,
  both POMs matched the tagged source, and all 36 CSS bundles in the JAR matched a local build of the same source;
- a status-only run of Publish validated release reported `VALIDATED` with exactly the parent and library coordinates.

One publish request ([run](https://github.com/danielbartl/shadwick/actions/runs/47797318419)) reached `PUBLISHED`. The
ten public Central files (five payloads, five signatures) are byte-identical to the verified staging files. A Java 21
consumer with an empty local repository resolved the parent and library from Central, compiled against
`ValueFormat`, `SwLoginForm`, `SwMessageInput`, `SwStatCard` and `SwNotFoundPage`, and loaded packaged CSS. The
GitHub release carries the same verified files.

## 0.2.0 — 17 November 2026

The [tagged source](https://github.com/danielbartl/shadwick/tree/v0.2.0) passed the complete
[Build workflow with 15 jobs](https://github.com/danielbartl/shadwick/actions/runs/44173158447). It adds to the 0.1.0 API
without removing or changing a declaration; the [release notes](https://github.com/danielbartl/shadwick/blob/main/docs/releases/0.2.0.md)
list three changes in behavior.

[Stage release](https://github.com/danielbartl/shadwick/actions/runs/44178146079) uploaded deployment
`80104015-4fae-4380-bec0-537f99a137aa`, which Central validated. Before publishing:

- all five detached signatures verified against public key `2C2AD8BB3979FE4A4E2269241EF738AE00E644CF`, fetched from
  keys.openpgp.org;
- the bundle's payloads matched the retained reference files, and both POMs matched the tagged source;
- a status-only run of Publish validated release reported `VALIDATED` with exactly the parent and library coordinates.

One publish request ([run](https://github.com/danielbartl/shadwick/actions/runs/44179724642)) reached `PUBLISHED`. The
five public Central files are byte-identical to the verified staging files and carry the same signatures. A Java 21
consumer with an empty local repository resolved the parent and library from Central and compiled against the wizard,
load-more list, CRUD, calendar heatmap and `ComponentIds` APIs.

A local release build of the same source matched the staged sources and POMs, but its JAR differed in one minified CSS
bundle: that build had dropped one declaration from the Maia embedded stylesheet. Three fresh local CSS builds matched
the staged JAR byte for byte, so the staged JAR is the correct one. The Javadoc JARs differ only in two scripts the
`javadoc` tool writes, which vary between Java 21 patch releases.

The [tagged source](https://github.com/danielbartl/shadwick/tree/v0.1.0) passed the complete
[Build workflow with 15 jobs](https://github.com/danielbartl/shadwick/actions/runs/42669752005). All five real signatures
were verified against the public signing key, and all five public Central payloads match the signed staging
export. A Java 21 consumer resolved the parent and library into an empty Maven repository, compiled the
`SwAppLayout` and heatmap APIs, and loaded packaged CSS, JavaScript and markup from the released JAR.

## Migrated platform baseline

[Wicket 11](https://wicket.apache.org/versions/wicket-11.x/) requires Java 21 and Jakarta Servlet 6.1. The repository
aligns Wicket core/extensions/tester to 11.0.0, compiles for Java 21, tests on Java 21/25 and uses Java 21 for
Docker, website and release builds. The examples use Spring Boot 4.1.2 / Spring 7 / Tomcat 11. Read
[compatibility](compatibility.md#moving-from-the-pre-release-wicket-10-build) for input validation, markup IDs and
fresh-session/page-store deployment requirements. Native/Ajax forms, serialization, resource loading and strict
CSP remain part of migration verification.

At the freeze, parent/child versions were `0.1.0`, the declared SCM tag was `v0.1.0`, and the output timestamp
was fixed at `2026-11-09T14:47:43Z`. The tag now preserves that reviewed source. During the freeze, changes
were limited to reviewed release-blocking fixes. The metadata gate rejects snapshots and requires
Wicket 11+ / Java 21+ / Servlet 6.1+ before staging.

## Frozen candidate review — 9 November 2026

The review covered the accumulated chart additions, Wicket 11 field behavior, readable lifecycle composition,
model detachment/serialization, candidate API and publication payload. The existing API baseline passed without
regeneration. Feature scope and public/protected declarations are frozen; further chart variants belong to a
later release.

Release checks now reject a binary whose embedded Maven coordinates differ from its candidate filename. Export
also removes stale managed snapshot artifacts and refuses unrelated files before deleting anything. Regression
tests cover both failures. The final Javadoc export was rebuilt from an empty generated documentation directory
to exclude pages left by earlier builds.

| Verification | Result |
| --- | --- |
| Java 21 and Java 25 release builds | 1,396 JVM tests pass on each JDK: 1,218 library and 178 examples. |
| Release tooling | All 26 Python checks pass; metadata, binary, sources and Javadoc checks pass. |
| Documentation | All 43 Node tests pass; the generated 68-page site passes its checks. |
| Packaged consumer | An external Java 21 consumer compiles against the exported JAR, renders heatmap/radial charts, round-trips its page and serves packaged CSS/JavaScript over Wicket resource URLs. |
| Signing rehearsal | The parent/library bundle passes payload/checksum checks and verification of all five detached signatures, using a disposable test key with uploads disabled. The test key was removed. |

The preceding migration run passed 249 focused Chromium/Firefox cases and a real Java 21 Docker smoke test.
The complete browser CI job subsequently passed for the tagged release commit. The disposable-key rehearsal
was followed by validated real-key staging; the disposable-key bundle was not published.

At review completion, commit/push, full CI, credentials, tagging, staging and publication were still pending.
Those steps were completed afterward for the published 0.1.0 release. The review itself created no tag or upload.

The first full candidate CI run subsequently passed 4,743 of 4,744 browser cases. A narrow German/RTL tooltip
assertion in Firefox exposed a sizing bug: wider axis glyphs left the tooltip too little of the plot width and
wrapped ordinary currency values unnecessarily. Cartesian tooltips now use the full chart-width limit,
including its axis area; long values still wrap. A wider-axis regression reproduces the old failure locally
in both browsers. The complete suite runs across ten showcase skin jobs and four component-class shards, with the failing
case checked first and diagnostic reports retained. The tagged fix passed the complete 15-job Build workflow before staging.

## Published scope

Central receives `dev.jbaby:shadwick-parent` as a POM and `dev.jbaby:shadwick` as a POM, library JAR, sources JAR
and Javadoc JAR. The `shadwick-examples` executable remains a separate demo application. Its classic Maven deploy
and Central publication are both disabled; release commands select only the parent and library reactor.

The prepared [changelog](https://github.com/danielbartl/shadwick/blob/main/CHANGELOG.md) and
[versioned release notes](https://github.com/danielbartl/shadwick/blob/main/docs/releases/0.1.0.md) describe the scope,
requirements and compatibility boundaries. Keep the candidate status until publication has been confirmed.

## Verify unsigned artifacts

During development, from a clean checkout with the current supported JDK:

```sh
./mvnw -B -Prelease -pl shadwick-core -am clean verify
python3 scripts/check-release.py collect
```

The `release` profile attaches sources and Javadoc only for the library. Javadoc keeps `all,-missing` doclint
checks; build errors and malformed links fail rather than being hidden. CI runs the full JVM suite with this
profile on Java 21 and 25 and checks the resulting archives.

`target/release/` contains the five unsigned artifacts and `SHA256SUMS`. The checker verifies the configured Java bytecode level,
the embedded Maven coordinates, automatic module name, packaged licenses/runtime/styles, source/Javadoc content
and exclusion of example/test classes. Export removes older managed candidate files and refuses unrelated files,
so the directory contains exactly five payload artifacts plus their checksum manifest. Fixed
`project.build.outputTimestamp` values make archive timestamps repeatable. Build release artifacts
with the release's minimum JDK consistently, and compare their checksums when rebuilding the same source.

## Configure signing and Central access

The manual staging workflow uses these GitHub Actions repository secrets:

| Secret | Value |
| --- | --- |
| `CENTRAL_USERNAME` | The Central Portal user-token username. |
| `CENTRAL_PASSWORD` | The corresponding token password. |
| `MAVEN_GPG_KEY` | The ASCII-armored exported OpenPGP secret signing key. |
| `MAVEN_GPG_PASSPHRASE` | The signing key's passphrase. |

Use the existing verified `dev.jbaby` namespace in Central Portal. Generate a Portal publishing token, then
configure the secrets through the repository's secure settings or `gh secret set` using stdin/file input.
Do not put key material, passphrases or token values in Git, command-line arguments, build logs or chat.
Publish the matching public key to a Central-supported public keyserver before staging; keep the private key private.

Maven GPG uses the Bouncy Castle signer, `bestPractices=true` and environment-provided key/passphrase values.
`actions/setup-java` writes the `central` server entry using environment-variable references. Local staging needs
an equivalent Maven settings entry with ID `central`; use the Portal token, not the account login password.

See [Central's requirements](https://central.sonatype.org/publish/requirements/),
[Portal Maven configuration](https://central.sonatype.org/publish/publish-portal-maven/) and
[Maven GPG signing](https://maven.apache.org/plugins/maven-gpg-plugin/sign-mojo.html).

## Exercise signing without uploading

With signing environment variables configured, create and check the bundle locally:

```sh
./mvnw -B -Prelease,central -pl shadwick-core -am deploy -DskipUpload=true
python3 scripts/check-release.py bundle --bundle target/central-publishing/central-bundle.zip
```

`skipUpload=true` builds the signed bundle without sending it to Central. `skipPublishing=true` instead excludes
a module from the bundle; it is the examples module's setting and is not the dry-run switch.

A rehearsal may use a disposable test key in a temporary directory. Such a bundle is test output and must not
be staged or announced as the real signed release. Validate detached signatures with the intended public key.

## Stage the tagged release

Commit the reviewed candidate changes to `main` and wait for the complete Build workflow, including its browser
job, to succeed for that exact commit. Review the release notes and artifact payload, and run
`python3 scripts/check-release.py metadata --tag v0.1.0` to check the final version and upgrade gate. Tagging and
staging are release actions, rather than a side effect of preparing files.

Run **Stage release** from `main`: open its page under Actions and click **Run workflow**; there is nothing to fill in.
It takes the version `main` has and the newest commit with a completed successful Build run. Commits after that one may
change the docs or the examples, but not the library, its POMs or the release notes; otherwise it stops until their run
is complete. It checks the POM/SCM metadata, and only then creates the annotated tag. A tag you pushed yourself is used
as it is and never moved, and a version that has a GitHub release, also a draft, isn't staged again. The workflow then
builds, signs and uploads the parent/library reactor with the Central plugin, waits for validation, and retains the
signed bundle and reference files as a workflow artifact. It also prepares a draft GitHub release using the
versioned release notes and those artifacts.

The Central configuration uses `autoPublish=false`. The workflow stages a validated deployment; public publication
is a separate action in Central Portal. Inspect that deployment's coordinates, signatures and contents before
publishing. Do not rerun a successful staging job simply to obtain a second deployment; use its retained result.

The **Publish validated release** workflow can perform the publication with the existing Central repository
secrets, so credentials stay inside GitHub Actions. Run it from `main` with the staged tag, deployment UUID and
successful staging run ID (`staging_run`);
leave `publish=false` first to inspect the status. It requires successful CI for the tagged source and the staged
workflow artifact bundle, checks the deployment ID and both exact Maven coordinates, and refuses an unvalidated
deployment. After inspection, run it with `publish=true`. It publishes once and waits for `PUBLISHED`; retrying a
deployment already publishing or published does not submit a second publication request.

After Central reports publication, resolve both coordinates from a fresh local Maven repository to verify
availability. Finalize the draft GitHub release from the existing tag using the versioned release notes and the retained
artifacts. Update the candidate/not-on-Central language in README, installation/compatibility/docs index, landing
page and machine-readable status together, and publish the website. Notes in the guides that mark features as
"New in X.Y.Z, not yet released" or "Changed in X.Y.Z, not yet released" become "New in X.Y.Z" / "Changed in X.Y.Z"
(find them with `grep -rn 'not yet released' docs README.md`). Then move development to the next snapshot
version and reset the development SCM tag to `HEAD`.

## Compatibility gate

Review the candidate [compatibility contract](compatibility.md). A matching API baseline is not a guarantee that
stored sessions migrate across builds. Confirm native/Ajax validation, partial replacement and callback behavior
using the relevant tests. Do not replace the API baseline or skip checks to make a release pass.
