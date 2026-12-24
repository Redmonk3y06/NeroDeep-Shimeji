# GitHub publishing workflow

1. **Review the diff before pushing.** Include the intended source, configuration, and runtime assets. Keep local artwork
   drafts (`Roon/`, `Roon2/`), build output, logs, settings, and private information out of the commit.
2. **Build and verify.** Run `mvn clean verify` with JDK 25 or newer. If the change affects startup, character behavior,
   installation, or packaging, extract the ZIP into a fresh folder and smoke-test the affected behavior. GitHub Actions
   also runs the Maven build and validates the distribution ZIP on pushes and pull requests. Check the workflow result
   after pushing and fix failures before considering the change ready.
3. **Review the README.** Update `README.md` when the change affects what users can download or do, the available
   characters, setup instructions, requirements, or documented behavior. Update `readme.txt` when the same change
   affects the guide bundled in the ZIP. Leave both files alone when their current wording is still accurate.
4. **Decide whether to release.** Cut a release when users would benefit from a new download, such as a new character,
   a significant behavior change, an important bug fix, or a change to installation or compatibility. Routine cleanup,
   CI changes, and wording edits can ship with the next planned release.
5. **Publish and verify a release.** Bump the Maven version in `pom.xml`, push the verified commit to `main`, and push a
   matching `v<version>` tag on that commit. GitHub Actions builds the tagged source and attaches the ZIP to GitHub
   Releases. Confirm the workflow succeeds and the release lists the expected ZIP. Summarize the user-facing changes
   in the release notes.
