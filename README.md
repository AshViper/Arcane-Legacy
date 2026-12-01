# Arcane Legacy

Forge 1.20.1 と NeoForge 1.21.1 の両方に対応するマルチローダー Mod（ModDevGradle 使用）。

| ディレクトリ | 内容 |
|---|---|
| `common/` | ローダー非依存コード。両ローダーのソースセットに直接取り込まれる（両 MC バージョンで共通の API のみ使用） |
| `forge-1.20.1/` | Forge 1.20.1 / Java 17（`net.neoforged.moddev.legacyforge`） |
| `neoforge-1.21.1/` | NeoForge 1.21.1 / Java 21（`net.neoforged.moddev`） |

ローダー固有処理は `common` の `IPlatformHelper` を各ローダーで実装し、`META-INF/services` 経由で読み込みます。

```
./gradlew build                 # 両方ビルド → */build/libs
./gradlew :forge-1.20.1:runClient
./gradlew :neoforge-1.21.1:runClient
```

バージョンは `gradle.properties` で管理。
