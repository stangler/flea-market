[English](README.md) | [日本語](README.ja.md)

# Flea Market (NeoForge / Minecraft 26.1)

A flea market system for Minecraft with a US-dollar-based virtual currency. List items at a fixed price, buy from other players and NPC villagers, and filter by category — even in single player.

> This is the **NeoForge** edition for Minecraft 26.1.2 (Java 25). A Forge 1.20.1 edition is available on the [`forge-1.20.1`](https://github.com/stangler/flea-market/tree/forge-1.20.1) branch. The auction system is a separate mod: [Auction House](https://github.com/stangler/auction-house).

## Features

- **Flea market**: list the stack in your main hand at a fixed price, buy from others, filter by category, and cancel your own listings.
- **NPC traders**: villagers and other NPCs list items and buy from the flea market on their own.
- **Currency**: every player receives $1,000 on first login.
- **Fee**: 5% (at least $1) is taken from the seller only when an item sells. NPC listings are fee-free.
- **English and Japanese**: all in-game text follows your Minecraft language setting (`en_us` / `ja_jp`). NPC names are localized as well.

## Requirements

- Minecraft Java Edition 26.1.2
- NeoForge 26.1.2.84 or later
- Java 25

For multiplayer, install the mod on both the server and every client.

## Installation

1. Install NeoForge for Minecraft 26.1.2.
2. Put `fleamarket-1.0.0.jar` into your `mods` folder.
3. Start Minecraft with the NeoForge profile.

## Commands

| Command | Description |
|---|---|
| `/market open` | Open the flea market |
| `/market balance` | Show your balance |
| `/market give <amount>` | Add money to yourself (operators / cheats only) |

## Saved data

Market data is stored in the world folder: `data/fleamarket/data.dat`.

## Building from source

Java 25 is required (managed with [mise](https://mise.jdx.dev/)).

```powershell
mise exec -- .\gradlew.bat build
```

The JAR is written to `build/libs/`. On Linux / macOS, use `mise exec -- ./gradlew build`.

## License

[MIT License](LICENSE)
