# Universal Coins 1.12.2

Build with Java 8 and `./gradlew --no-daemon setupCiWorkspace build`. The packaged runtime JAR must use Java 8 bytecode and Forge 1.12.2's SRG mappings.

Keep the `universalcoins` mod ID, existing registry names, card/account data, and saved vendor tags compatible. Research logic belongs in `universalcoins.research`. Keep purchase validation and mutations on the server thread. Call the existing Universal Accounts methods for card payments. Optional mods should be accessed through Forge's registry and native item stacks.

Use American English for maintained game strings. Keep routine telemetry and update checks out of the mod. Do not introduce an `Unbreakable` tag or custom enchants on the normal gear banner.

Keep the version, changelog, and development handoff current. Ship each release on its version tag with one playable JAR and the SHA-256 in the release notes.
