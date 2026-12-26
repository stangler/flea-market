[English](README.md) | [日本語](README.ja.md)

# Flea Market (NeoForge / Minecraft 26.1)

Minecraft にフリーマーケットを追加する Mod です。通貨は米ドル。手に持ったアイテムを定価で出品し、他のプレイヤーや NPC 村人から購入できます。カテゴリで絞り込めるほか、シングルプレイでも遊べます。

> これは Minecraft 26.1.2（Java 25）向けの **NeoForge 版**です。Forge 1.20.1 版は [`forge-1.20.1` ブランチ](https://github.com/stangler/flea-market/tree/forge-1.20.1) にあります。オークション機能は別 Mod [Auction House](https://github.com/stangler/auction-house) です。

## 主な機能

- **フリーマーケット**: 手に持っているスタックを定価で出品、他の出品を購入、カテゴリで絞り込み、自分の出品を取消。
- **NPC の参加**: 村人などの NPC が出品し、フリマでの購入も行います。
- **通貨**: 初回ログイン時に $1,000 を付与。
- **手数料**: 売れた場合のみ、出品者から5%(最低$1)。NPC の出品は手数料無料。
- **日英対応**: ゲーム内の表示は Minecraft の言語設定(`en_us` / `ja_jp`)に追従します。NPC 名も翻訳されます。

## 動作環境

- Minecraft Java Edition 26.1.2
- NeoForge 26.1.2.84 以降
- Java 25

マルチプレイでは、サーバーと全クライアントの両方に導入してください。

## インストール

1. Minecraft 26.1.2 用の NeoForge を導入します。
2. `fleamarket-1.0.0.jar` を `mods` フォルダに入れます。
3. NeoForge のプロファイルで Minecraft を起動します。

## コマンド

| コマンド | 説明 |
|---|---|
| `/market open` | フリーマーケットを開く |
| `/market balance` | 残高を表示 |
| `/market give <金額>` | 自分の残高を追加(OP・チート有効時のみ) |

## セーブデータ

ワールドフォルダの `data/fleamarket/data.dat` に保存されます。

## ソースからのビルド

Java 25 が必要です（[mise](https://mise.jdx.dev/) で管理）。

```powershell
mise exec -- .\gradlew.bat build
```

JAR は `build/libs/` に出力されます。Linux / macOS では `mise exec -- ./gradlew build` を使います。

## ライセンス

[MIT License](LICENSE)
