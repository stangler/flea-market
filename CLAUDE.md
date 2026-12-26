# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Build & Run

```powershell
mise exec -- .\gradlew.bat build        # build
mise exec -- .\gradlew.bat runClient    # launch dev client
mise exec -- .\gradlew.bat runServer    # launch dev server
```

- Java 25 (managed by mise via `.mise.toml`) / NeoForge 26.1.2.84 / Minecraft 26.1.2 / Gradle 9.6.1
- Distribution jar → `build/libs/fleamarket-1.0.0.jar`
- No test directory
- Write files as UTF-8 **without BOM**. Do not use PowerShell `Set-Content -Encoding UTF8` (adds BOM).

## Branches

- `main` — NeoForge edition (Minecraft 26.1.2, Java 25). This is what the code here targets.
- `forge-1.20.1` — Forge 1.20.1 edition.

## Architecture

Flea Market was split out from the combined AuctionMod. It keeps only the flea-market side; the auction side lives in the separate `auction-house` mod. Both are standalone mods with no cross-dependency.

### Entry point
`FleaMarketMod.java` — `@Mod("fleamarket")`. Registers Items / MenuTypes / Network via the mod `IEventBus`, subscribes `PlayerLoginHandler` and `MobBuyerScheduler` on `NeoForge.EVENT_BUS`, and registers the `/market` command on `RegisterCommandsEvent`.

### Network layer
NeoForge `RegisterPayloadHandlersEvent` / `PayloadRegistrar`. Each payload implements `CustomPacketPayload` with a `STREAM_CODEC` and `TYPE`.

- **`ModNetwork.java`** — registers all payloads and holds C→S handlers. S→C handlers call `ClientNetworkHandler` (guarded so server JVM never touches client classes).
- **`ClientNetworkHandler.java`** — client-only. Never call `Minecraft.getInstance()` from server-side classes; go through here.
- **`payload/*`** — `BuyPayload`, `SellPayload`, `CancelListingPayload` (C→S); `OpenMarketPayload`, `SyncListingsPayload`, `ErrorMessagePayload` (S→C). Server→client sends use `PacketDistributor.sendToPlayer`; client→server uses `ClientPacketDistributor.sendToServer`.

### Localization
All player-facing text is localized. Never hardcode display strings.

- Translation keys live in `src/main/resources/assets/fleamarket/lang/en_us.json` and `ja_jp.json`. The active language follows the Minecraft client setting.
- Screen strings use `Component.translatable(...)`.
- Server-side messages: build a `Component.translatable(...)` and send it as JSON via `com.example.fleamarket.util.I18n.toJson(...)`; the client resolves it in its own language. JSON conversion uses `ComponentSerialization.CODEC` + `JsonOps`.
- NPC internal IDs (e.g. `villager_a`, `wandering_trader`) are language-agnostic. Display names resolve via the `mob.fleamarket.<id>` key. Never store localised NPC names in saved data.

### Data persistence (Codec-based `SavedData`)
NeoForge `SavedDataType<T>` + `Codec<T>` (not `CompoundTag`).

- **`MarketSavedData`** — flea listings (`Map<UUID, MarketListing>`), balances (`Map<UUID, Long>`), first-login bonus flag (`Set<UUID>`). Saved as `data/fleamarket/data.dat` via `Identifier.fromNamespaceAndPath("fleamarket", "data")`.
  - `pendingItems` is intentionally absent — it only existed for offline auction-winner delivery, which belongs to the auction mod.
- `MarketListing` has its own `Codec` using `ItemStack.CODEC`.

### Domain model
- **`MarketListing`** — `listingId`, `sellerName` (NPC internal ID or player name), `sellerId`, `itemStack`, `price`, `sold`. NPC listings are identified by `sellerName` matching `MobConstants`.
- **`FleaMarketMenu`** — slotless `AbstractContainerMenu`; data flows only via packets / SavedData.

### NPC system
- **`MobConstants`** — buyer NPC IDs (`MOB_NAMES`: villager_a–e, wandering_trader, witch, vindicator, pillager_2) and seller-only IDs (`SELLER_ONLY_NAMES`: steve, alex). `mobUUID(id)` = `UUID.nameUUIDFromBytes(id)`.
- **`MobListingGenerator`** — seeds initial listings on world load; `replenishMarketIfNeeded()` refills after a purchase.
- **`MobBuyerScheduler`** — every 60s: initialize NPC balances ($1,000), then 30% chance to buy one random active listing.

### Fee
`MarketSavedData.calcFee(price)` — 5%, minimum $1, charged to the seller only on sale. NPC sellers are fee-free.

### Packet flow
```
C→S: BuyPayload / SellPayload / CancelListingPayload
S→C: OpenMarketPayload / SyncListingsPayload / ErrorMessagePayload
```
