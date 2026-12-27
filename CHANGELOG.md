# Changelog

All notable changes to Luminara will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [2.0.0]

### Added

- Added a dedicated-server build for Fabric on Minecraft 1.20.1, with Bukkit and Spigot plugin support. The build targets Fabric Loader 0.16.9 or newer and Fabric API 0.92.1+1.20.1 or newer.
- Added experimental native Paper plugin loading on Forge and Fabric, including support for `paper-plugin.yml`, plugin bootstrappers, and plugin loaders. Compatibility with every Paper plugin is not guaranteed.
- The server now lists discovered Bukkit/Spigot and Paper plugins before initialization.
- The server checks for newer Luminara releases in the background at startup and logs a download link for a matching build when one is available.
- Added build-time Paper API packaging checks for both loader JARs and smoke-test fixtures for Paper plugin discovery and loading.

### Changed

- Moved server settings to `config/luminara-common.toml`. If the TOML file is missing, startup imports the server-root `luminara.yml` and leaves the original file intact. Review the generated TOML after upgrading; subsequent changes to the YAML file have no effect.
- Adopted the MultiLoader Gradle layout (`common`, `fabric`, and `forge`). `./gradlew build` now produces self-contained server mod JARs in `fabric/build/libs/` and `forge/build/libs/`. CI uploads both JARs with a shared `SHA256SUMS` file.
- Configured Gradle dependency locking across loader projects to allow Minecraft's OS-specific libraries on Linux and macOS without relaxing locks for other dependencies.
- Moved Luminara's internal Java packages from `io.izzel.arclight` to `org.craftamethyst.luminara`. Integrations that reference those internals directly may need updating.
- Switched server metrics to the official bStats library. To opt out, set `enabled: false` in `bStats/config.yml` in the server directory.
- Updated the startup banner.
- The shutdown watchdog now forces an exit only if blocking threads remain after the grace period, which can be set with `-Dluminara.shutdown-watchdog-grace-period-millis` (default: 5,000 ms).

### Removed

- Removed third-party IP geolocation requests and the corresponding country and location charts from server metrics.
- Removed the legacy Forge-only root `verify` workflow. CI no longer runs the native Forge smoke test or the separate Windows Forge JAR verification job.

### Fixed

- Fixed recursive Forge-to-Bukkit permission checks that could cause stack overflows, including when an offline-style lookup targets a connected player.
- Fixed `AsyncCatcher` so it does not execute the original call when the guard has already handled it with no return value. Blocking calls now cancel work that is still queued when the caller times out.
- Fixed Forge entity teleport handling when a plugin clears the destination or redirects the teleport to another world. Unsupported redirects now cancel cleanly.
- Fixed plugin remapping caches staying stale after the bundled Spigot mappings change, and improved compatibility with plugins using TabooLib's runtime NMS mappings.
- Improved EssentialsX compatibility with the hybrid server environment.

### Security

- Forge accepts legacy BungeeCord forwarding only from proxy addresses listed in `compatibility.bungee-trusted-proxies`. When upgrading a backend that uses a remote proxy, add the proxy's address to `config/luminara-common.toml`.
- Startup rejects an empty `velocity.forwarding-secret` when Velocity forwarding is enabled.
- Fixed Forge login throttling so cleanup expires only old entries rather than clearing active rate-limit records.

[2.0.0]: https://github.com/CraftAmethyst/Luminara/compare/Trials/1.0.16...cac7f0efce32d2100496ca4482e6deeb75fb8dc9
