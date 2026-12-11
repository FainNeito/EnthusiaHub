# Releasing EnthusiaHub

The release workflow is manual. Run it on the target repository's master branch only. Default mode **verify** creates a verification artifact and no tag or release. Select **draft** or **publish** only when authorized for that repository and that exact reviewed merge. A draft is not a production deployment.

1. Review the full diff and the GitHub checks. Confirm the pull request merged into this repository's master branch. Copy the full 40-character merge SHA and exact plugin version, without the v prefix.
2. The read-only build job checks that dispatch, checkout, reviewed SHA, current master and merged pull request agree. It runs the Python guard tests, Gradle tests and shadowJar with Gradle 8.13 and Temurin 23. The output must be one matching shaded Hub JAR containing the plugin, PvP kit and bundled configurations. Assets are the JAR, SOURCE and SHA256SUMS.
3. The isolated release job runs only when explicitly selected and does not check out source or run project code. It checks the artifact checksum, version, branch head and tag uniqueness again. Existing tags are not overwritten. If master moved or validation fails, do not reuse the old artifact. Review the new merge and run verify again.
4. **Do not deploy from the verification outcome alone.** Compare classes and resources against the actual running JAR and all staged JARs. Preserve each relevant command, permission, configuration key and data dependency. Review configuration merges rather than replacing saved files. Hold if any existing behavior cannot be accounted for. A release is not approval to stage, reload, switch servers or restart.
5. Use the acceptance matrix in hub-pvp-restoration.md. Test with and without Floodgate, confirm unprivileged access and review any command whitelist changes; staff-only options must stay private. No new public command is introduced by this change.

Local development: run `python3 -B scripts/test_verify_release.py` and `gradle clean test shadowJar`. Offline tests are not proof of branch protection, upstream authorization, loaded state, or end-user acceptance.
