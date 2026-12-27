[English](README.md) | [日本語](README.ja.md)

# Flea Market (NeoForge / Minecraft 26.1)

A flea market system for Minecraft with a US-dollar-based virtual currency. List items at a fixed price, buy from other players and NPC villagers, and filter by category — even in single player.

> This is the **NeoForge** edition for Minecraft 26.1.2 (Java 25). A Forge 1.20.1 edition is available on the [`forge-1.20.1`](https://github.com/stangler/flea-market/tree/forge-1.20.1) branch. The auction system is a separate mod: [Auction House](https://github.com/stangler/auction-house).

## Features

- **Open without typing commands**: right-click the **Shop Bell** (`shop_bell`) or press **M** (rebindable in Options → Controls → Key Binds, category "Flea Market") to open the market. You get one Shop Bell on your first login; if you lose it, craft another with 1 gold ingot + 1 stick.
- **Flea market**: pick an item from your inventory in the Sell tab, set a price, and list the whole stack. Buy from others, filter by category, and cancel your own listings.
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
2. Put `fleamarket-1.2.0-neoforge-26.1.2.jar` into your `mods` folder.
3. Start Minecraft with the NeoForge profile.

## Opening the market

There are three ways to open the flea market. You do not need to know any commands.

1. **Shop Bell item** — right-click it. You receive one on your first login and it is never consumed.
2. **Key** — press **M** by default. Rebind it in *Options → Controls → Key Binds → Flea Market → Open Flea Market*. The key only sends a request to the server; the server opens the screen, exactly like `/market open`.
3. **Command** — `/market open`.

The Shop Bell can be crafted again if lost: 1 gold ingot above 1 stick (a vertical two-slot recipe).

Both the Shop Bell and the Dollar Coin are available in the creative tab **Flea Market**.

## Selling an item

Open the **Sell** tab in the flea market screen.

1. **Pick an item to sell** — click one of your items (main inventory 27 slots + hotbar 9 slots). The Shop Bell and the Dollar Coin cannot be listed; they appear darkened and the server rejects them.
2. The selected item is highlighted with a green frame, and its name and count are shown next to the grid. Hovering an item shows its tooltip.
3. **Enter a price** — the List item button stays disabled until an item is picked and a price is entered.
4. Click **List item** — the whole stack is listed at that price (no partial stacks). A 5% fee (min $1) is charged only when it sells.

The client only sends the chosen slot number and the price; the server verifies the slot contents itself, so items cannot be faked. On narrow screens the sell form and the item list are switched with a button.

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
