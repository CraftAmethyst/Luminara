<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="assets/banner-dark.png">
    <img src="assets/banner.png" alt="Luminara: Run Bukkit, Spigot and Paper plugins on Forge and Fabric servers." width="100%">
  </picture>
</p>

<p align="center">
  <a href="./README_sc.md">简体中文</a>
  &nbsp;·&nbsp;
  <strong>English</strong>
</p>

<p align="center">
  <a href="https://github.com/CraftAmethyst/Luminara/releases"><img alt="Latest release" src="https://img.shields.io/github/v/release/CraftAmethyst/Luminara?style=flat&label=release"></a>
  <a href="https://github.com/CraftAmethyst/Luminara/stargazers"><img alt="GitHub stars" src="https://img.shields.io/github/stars/CraftAmethyst/Luminara?style=flat&label=stars"></a>
  <a href="https://github.com/CraftAmethyst/Luminara/forks"><img alt="GitHub forks" src="https://img.shields.io/github/forks/CraftAmethyst/Luminara?style=flat&label=forks"></a>
  <a href="https://github.com/CraftAmethyst/Luminara/issues"><img alt="Open issues" src="https://img.shields.io/github/issues/CraftAmethyst/Luminara?style=flat&label=issues"></a>
  <a href="https://github.com/CraftAmethyst/Luminara/commits/stable/Trials"><img alt="Last commit" src="https://img.shields.io/github/last-commit/CraftAmethyst/Luminara/stable/Trials?style=flat&label=last%20commit"></a>
  <a href="LICENSE"><img alt="License" src="https://img.shields.io/github/license/CraftAmethyst/Luminara?style=flat&label=license"></a>
</p>

<p align="center">
  <a href="https://craftamethyst.github.io/lumdl/"><strong>Download Luminara</strong></a>
  &nbsp;·&nbsp;
  <a href="https://craftamethyst.github.io/lumdoc/"><strong>Read the documentation</strong></a>
  &nbsp;·&nbsp;
  <a href="https://discord.gg/xn8KGphcvS">Discord (International)</a>
  &nbsp;·&nbsp;
  <a href="https://qm.qq.com/q/5S00vXfQpq">QQ Group <code>929252864</code> (China only)</a>
</p>

<hr>

Luminara is a fork of the [Arclight](https://github.com/IzzelAliz/Arclight) server. It brings Bukkit, Spigot, and Paper plugin compatibility to Forge and Fabric servers.

## Features

- Distributed as a standard mod.
- Better compatibility between mods and plugins.
- Compatible with Adventure, MiniMessage, signed chat (`signed-chat`), and selected Paper APIs.
- Supports Velocity Modern forwarding on the `stable/Trials` 1.20.1 branch.

## Supported versions

| Component | `stable/Trials` | `stable/FeudalKings` |
| --- | --- | --- |
| Minecraft | 1.20.1 | 1.21.1 |
| JDK | 17, 21 | 21, 25 |
| Forge | ≥ 47.4.0 | Not supported |
| NeoForge | Not supported | ≥ 21.1.117 |
| Fabric Loader | ≥ 0.16.9 | ≥ 0.16.0 |
| Fabric API | ≥ 0.92.1+1.20.1 | ≥ 0.115.0 |
| CraftBukkit | `v1_20_R1` | `v1_21_R1` |

## Download and build

Download the latest build from the [Luminara download site](https://craftamethyst.github.io/lumdl/). To build from source, use Java 17 and run:

```bash
./gradlew build
```

The project follows the [MultiLoader-Template](https://github.com/jaredlll08/MultiLoader-Template) 1.20.1 layout. One build produces the shared, Fabric, and Forge artifacts:

| Module | Output |
| --- | --- |
| `common` | `common/build/libs/luminara-common-1.20.1-*.jar` |
| `fabric` | `fabric/build/libs/luminara-fabric-1.20.1-*.jar` |
| `forge` | `forge/build/libs/luminara-forge-1.20.1-*.jar` |

The Fabric and Forge JARs are self-contained. Place the appropriate JAR in the server's `mods/` directory to start it. CI also stages both loader JARs and `build/libs/SHA256SUMS` in `build/libs`; verify downloaded files with:

```bash
sha256sum -c build/libs/SHA256SUMS
```

See [CONTRIBUTING.md](CONTRIBUTING.md) for the development workflow.

## Server configuration

Forge and Fabric store Luminara settings in `config/luminara-common.toml`.

If the TOML file does not exist at startup, Luminara imports `luminara.yml` from the server root and keeps the original YAML file. Restart the server after changing settings that are read during startup.

## Support

Read the [documentation](https://craftamethyst.github.io/lumdoc/) before asking a question.

- Report bugs and suggestions in [Issues](https://github.com/CraftAmethyst/Luminara/issues).
- Ask general questions in [Discord](https://discord.gg/xn8KGphcvS) or the QQ group <code>929252864</code> ([join](https://qm.qq.com/q/5S00vXfQpq)).
- Report security vulnerabilities privately according to the [Security Policy](SECURITY.md).
- See the [Support Policy](SUPPORT.md) for the supported environment and issue reporting guidance.

## Project resources

- [Documentation](https://craftamethyst.github.io/lumdoc/)
- [Contributing](CONTRIBUTING.md)
- [Code of Conduct](CODE_OF_CONDUCT.md)
- [Security Policy](SECURITY.md)
- [Support Policy](SUPPORT.md)
- [Upstream Arclight project](https://github.com/IzzelAliz/Arclight)

## Star history

If Luminara helps you, consider giving the project a Star.

[![Luminara GitHub star history](https://api.star-history.com/svg?repos=CraftAmethyst/Luminara&type=Date)](https://www.star-history.com/#CraftAmethyst/Luminara&Date)

## License

Luminara is licensed under the [GNU General Public License v3.0](LICENSE). Inherited Arclight code remains subject to its attribution requirements and upstream notices.
