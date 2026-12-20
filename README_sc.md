<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="assets/banner-zh-dark.png">
    <img src="assets/banner-zh.png" alt="Luminara：在 Forge 和 Fabric 服务端运行 Bukkit、Spigot 和 Paper 插件" width="100%">
  </picture>
</p>

<p align="center">
  <strong>简体中文</strong>
  &nbsp;·&nbsp;
  <a href="./README.md">English</a>
</p>

<p align="center">
  <a href="https://github.com/CraftAmethyst/Luminara/releases"><img alt="最新版本" src="https://img.shields.io/github/v/release/CraftAmethyst/Luminara?style=flat&label=release"></a>
  <a href="https://github.com/CraftAmethyst/Luminara/stargazers"><img alt="GitHub Stars" src="https://img.shields.io/github/stars/CraftAmethyst/Luminara?style=flat&label=stars"></a>
  <a href="https://github.com/CraftAmethyst/Luminara/forks"><img alt="GitHub Forks" src="https://img.shields.io/github/forks/CraftAmethyst/Luminara?style=flat&label=forks"></a>
  <a href="https://github.com/CraftAmethyst/Luminara/issues"><img alt="开放 Issue 数" src="https://img.shields.io/github/issues/CraftAmethyst/Luminara?style=flat&label=issues"></a>
  <a href="https://github.com/CraftAmethyst/Luminara/commits/stable/Trials"><img alt="最后提交" src="https://img.shields.io/github/last-commit/CraftAmethyst/Luminara/stable/Trials?style=flat&label=last%20commit"></a>
  <a href="LICENSE"><img alt="许可证" src="https://img.shields.io/github/license/CraftAmethyst/Luminara?style=flat&label=license"></a>
</p>

<p align="center">
  <a href="https://craftamethyst.github.io/lumdl/"><strong>下载 Luminara</strong></a>
  &nbsp;·&nbsp;
  <a href="https://craftamethyst.github.io/lumdoc/"><strong>访问文档</strong></a>
  &nbsp;·&nbsp;
  <a href="https://discord.gg/xn8KGphcvS">Discord（国际）</a>
  &nbsp;·&nbsp;
  <a href="https://qm.qq.com/q/5S00vXfQpq">QQ 群 <code>929252864</code>（仅中国）</a>
</p>

<hr>

Luminara 是 [Arclight](https://github.com/IzzelAliz/Arclight) 服务端的分支，为 Forge 和 Fabric 服务端提供 Bukkit、Spigot 和 Paper 插件兼容能力。

## 核心能力

- 以标准 Mod 形式提供。
- 提供更好的模组与插件兼容性。
- 兼容 Adventure、MiniMessage、签名聊天（`signed-chat`）以及部分 Paper API。
- `stable/Trials` 1.20.1 分支支持 Velocity Modern 转发。

## 支持版本

| 组件 | `stable/Trials` | `stable/FeudalKings` |
| --- | --- | --- |
| Minecraft | 1.20.1 | 1.21.1 |
| JDK | 17、21 | 21、25 |
| Forge | ≥ 47.4.0 | 不支持 |
| NeoForge | 不支持 | ≥ 21.1.117 |
| Fabric Loader | ≥ 0.16.9 | ≥ 0.16.0 |
| Fabric API | ≥ 0.92.1+1.20.1 | ≥ 0.115.0 |
| CraftBukkit | `v1_20_R1` | `v1_21_R1` |

## 下载与构建

前往 [Luminara 下载站](https://craftamethyst.github.io/lumdl/) 获取最新构建。使用 Java 17 从源码构建：

```bash
./gradlew build
```

项目采用 [MultiLoader-Template](https://github.com/jaredlll08/MultiLoader-Template) 1.20.1 布局，一次构建即可生成共享、Fabric 和 Forge 产物：

| 模块 | 产物 |
| --- | --- |
| `common` | `common/build/libs/luminara-common-1.20.1-*.jar` |
| `fabric` | `fabric/build/libs/luminara-fabric-1.20.1-*.jar` |
| `forge` | `forge/build/libs/luminara-forge-1.20.1-*.jar` |

Fabric 和 Forge JAR 均为自包含产物。将对应 JAR 放入服务端的 `mods/` 目录即可启动。CI 还会将两个 loader JAR 与 `build/libs/SHA256SUMS` 统一放入 `build/libs`，可使用以下命令校验下载文件：

```bash
sha256sum -c build/libs/SHA256SUMS
```

开发流程见 [CONTRIBUTING.md](CONTRIBUTING.md)。

## 服务端配置

Forge 和 Fabric 都使用 `config/luminara-common.toml` 保存 Luminara 设置。

启动时如果 TOML 文件不存在，Luminara 会从服务端根目录导入 `luminara.yml`，并保留原 YAML 文件。修改启动时读取的设置后，请重启服务端使其生效。

## 技术支持

提问前请先阅读[项目文档](https://craftamethyst.github.io/lumdoc/)。

- 在 [Issue](https://github.com/CraftAmethyst/Luminara/issues) 中报告 Bug 或提出建议。
- 在 [Discord](https://discord.gg/xn8KGphcvS) 或 QQ 群 <code>929252864</code>（[加入群聊](https://qm.qq.com/q/5S00vXfQpq)）中讨论一般问题。
- 按照[安全政策](SECURITY.md)私下报告安全漏洞。
- 支持范围和问题报告要求见[支持政策](SUPPORT.md)。

## 项目资源

- [项目文档](https://craftamethyst.github.io/lumdoc/)
- [贡献指南](CONTRIBUTING.md)
- [行为准则](CODE_OF_CONDUCT.md)
- [安全政策](SECURITY.md)
- [支持政策](SUPPORT.md)
- [上游 Arclight 项目](https://github.com/IzzelAliz/Arclight)

## Star 历史

如果 Luminara 对你有帮助，欢迎给项目一个 Star。

[![Luminara GitHub Star 历史](https://api.star-history.com/svg?repos=CraftAmethyst/Luminara&type=Date)](https://www.star-history.com/#CraftAmethyst/Luminara&Date)

## License

Luminara 依据 [GNU 通用公共许可证 v3.0](LICENSE) 授权。继承自 Arclight 的代码仍受其署名要求和上游声明约束。
