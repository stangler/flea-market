# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Build & Run

```powershell
mise exec -- .\gradlew.bat build        # build
mise exec -- .\gradlew.bat runClient    # launch dev client
mise exec -- .\gradlew.bat runServer    # launch dev server
```

- Java 17 (managed by mise via `.mise.toml`) / Forge 47.4.0 / Minecraft 1.20.1 / Gradle 9.x
- Distribution jar → `build/libs/fleamarket-forge-1.20.1-1.0.0.jar`
- No test directory
- Write files as UTF-8 **without BOM**. Do not use PowerShell `Set-Content -Encoding UTF8` (adds BOM).

## Architecture

Flea Market was split out from the combined AuctionMod. It keeps only the flea-market side; the auction side lives in the separate `auction-house` mod. Both are standalone Forge mods with no cross-dependency.

### Entry point
`FleaMarketMod.java` — `@Mod("fleamarket")`. Registers Items / MenuTypes / Network via `IEventBus`, subscribes `PlayerLoginHandler` and `MobBuyerScheduler`, and registers the `/market` command on `RegisterCommandsEvent`.

### Network layer
Forge 1.x `SimpleChannel` with `CustomPacketPayload`-style `FriendlyByteBuf` codecs. Each payload is a `record` with static `encode`/`decode`.

- **`ModNetwork.java`** — registers all payloads and holds C→S handlers (buy/sell/cancel). S→C handlers delegate to `ClientNetworkHandler` via `DistExecutor.unsafeRunWhenOn(DIST.CLIENT)`.
- **`ClientNetworkHandler.java`** — client-only. Never call `Minecraft.getInstance()` from server-side classes; go through here.
- **`payload/*`** — `BuyPayload`, `SellPayload`, `CancelListingPayload` (C→S); `OpenMarketPayload`, `SyncListingsPayload`, `ErrorMessagePayload` (S→C).

### Localization
All player-facing text is localized. Never hardcode display strings.

- Translation keys live in `src/main/resources/assets/fleamarket/lang/en_us.json` and `ja_jp.json`. The active language follows the Minecraft client setting.
- Screen strings use `Component.translatable(...)`.
- Server-side messages: build a `Component.translatable(...)` and send it as JSON via `com.example.fleamarket.util.I18n.toJson(...)`; the client resolves it in its own language. `ClientNetworkHandler` decodes JSON back to a string for display.
- NPC internal IDs (e.g. `villager_a`, `wandering_trader`) are language-agnostic. Display names resolve via the `mob.fleamarket.<id>` key. Never store localised NPC names in saved data.

### Data persistence (NBT `SavedData`)
- **`MarketSavedData`** — flea listings (`Map<UUID, MarketListing>`), balances (`Map<UUID, Long>`), first-login bonus flag (`Set<UUID>`). Saved as `data/fleamarket_data.dat`.
  - Note: `pendingItems` from the original combined mod was removed — it only existed for offline auction-winner delivery, which now belongs to the auction mod.

### Domain model
- **`MarketListing`** — `listingId`, `sellerName` (NPC internal ID or player name), `sellerId`, `itemStack`, `price`, `sold`. NPC listings are identified by `sellerName` matching `MobConstants`.
- **`FleaMarketMenu`** — slotless `AbstractContainerMenu`; data flows only via packets / SavedData.

### NPC system
- **`MobConstants`** — buyer NPC IDs (`MOB_NAMES`: villager_a–e, wandering_trader, witch, vindicator, pillager_2) and seller-only IDs (`SELLER_ONLY_NAMES`: steve, alex). `mobUUID(id)` = `UUID.nameUUIDFromBytes(id)`.
- **`MobListingGenerator`** — seeds initial listings on world load; `replenishMarketIfNeeded()` refills after a purchase.
- **`MobBuyerScheduler`** — every 60s: initialize NPC balances (¥10,000), then 30% chance to buy one random active listing.

### Fee
`MarketSavedData.calcFee(price)` — 5%, minimum ¥1, charged to the seller only on sale. NPC sellers are fee-free.

### Packet flow
```
C→S: BuyPayload / SellPayload / CancelListingPayload
S→C: OpenMarketPayload / SyncListingsPayload / ErrorMessagePayload
```
