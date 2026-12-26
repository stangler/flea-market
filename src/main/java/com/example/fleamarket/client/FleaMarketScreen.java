package com.example.fleamarket.client;

import com.example.fleamarket.network.payload.BuyPayload;
import com.example.fleamarket.network.payload.CancelListingPayload;
import com.example.fleamarket.network.payload.SellPayload;
import com.example.fleamarket.network.payload.SyncListingsPayload;
import com.example.fleamarket.util.I18n;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class FleaMarketScreen extends Screen {

    private static final String K = "screen.fleamarket.";

    // ── 上位タブ ──
    private enum MainTab { BROWSE, SELL }
    private MainTab mainTab = MainTab.BROWSE;

    private List<SyncListingsPayload.ListingDto> listings = new ArrayList<>();
    private long balance = 0;

    private int scrollOffset = 0;
    private static final int ROWS_VISIBLE = 8;
    private static final int ROW_HEIGHT = 20;

    // ---- レイアウト定数 ----
    private static final int PANEL_Y    = 10;
    private static final int MAIN_TAB_Y = 22;
    private static final int MAIN_TAB_H = 14;
    private static final int TAB_Y      = 38;
    private static final int TAB_H      = 13;
    private static final int HEADER_Y   = 53;
    private static final int LIST_Y     = 69;

    private String selectedCategory = ItemCategory.ALL;

    private Component statusMessage = Component.empty();
    private int    statusColor   = 0xFFFFFFFF;
    private int    statusTimer   = 0;

    private Button scrollUpBtn;
    private Button scrollDownBtn;

    private EditBox priceBox;
    private Button sellButton;

    public FleaMarketScreen() {
        super(Component.translatable(K + "title"));
    }

    @Override
    protected void init() {
        super.init();
    }

    @Override
    protected void rebuildWidgets() {
        this.clearWidgets();

        int w = this.width;
        int panelW = Math.min(520, w - 40);
        int panelX = (w - panelW) / 2;

        if (mainTab == MainTab.BROWSE) {
            priceBox = null;
            int scrollBtnX = panelX + panelW - 20;
            scrollUpBtn = Button.builder(Component.literal("▲"),
                btn -> scrollOffset = Math.max(0, scrollOffset - 1))
                .bounds(scrollBtnX, LIST_Y, 18, 18).build();
            this.addRenderableWidget(scrollUpBtn);

            scrollDownBtn = Button.builder(Component.literal("▼"),
                btn -> {
                    int max = Math.max(0, getFilteredListings().size() - ROWS_VISIBLE);
                    scrollOffset = Math.min(max, scrollOffset + 1);
                })
                .bounds(scrollBtnX, LIST_Y + 20, 18, 18).build();
            this.addRenderableWidget(scrollDownBtn);

        } else {
            int sellPanelY = MAIN_TAB_Y + MAIN_TAB_H + 60;

            priceBox = new EditBox(this.font,
                panelX + 4, sellPanelY + 20, 160, 18,
                Component.translatable(K + "price_label"));
            priceBox.setMaxLength(10);
            priceBox.setHint(Component.translatable(K + "price_hint"));
            priceBox.setFilter(s -> s.isEmpty() || s.matches("\\d+"));
            this.addRenderableWidget(priceBox);

            sellButton = Button.builder(
                Component.translatable(K + "sell_button"),
                btn -> doSell()
            ).bounds(panelX + 170, sellPanelY + 19, 80, 20).build();
            this.addRenderableWidget(sellButton);
        }
    }

    // ---- フィルタリング ----

    private List<SyncListingsPayload.ListingDto> getFilteredListings() {
        if (ItemCategory.ALL.equals(selectedCategory)) {
            return listings;
        }
        List<SyncListingsPayload.ListingDto> result = new ArrayList<>();
        for (var dto : listings) {
            ItemStack stack = makeIconStack(dto.itemId(), dto.itemCount());
            if (selectedCategory.equals(ItemCategory.get(stack))) {
                result.add(dto);
            }
        }
        return result;
    }

    private UUID getLocalPlayerId() {
        if (this.minecraft != null && this.minecraft.player != null) {
            return this.minecraft.player.getUUID();
        }
        return null;
    }

    private boolean isOwnListing(SyncListingsPayload.ListingDto dto) {
        UUID id = getLocalPlayerId();
        return id != null && id.equals(dto.sellerId());
    }

    // ---- 描画 (NeoForge 26.x: GuiGraphicsExtractor) ----

    @Override
    public void extractBackground(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTick) {
        gfx.fill(0, 0, this.width, this.height, 0xC0101018);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float delta) {
        this.extractBackground(gfx, mouseX, mouseY, delta);

        int w = this.width;
        int h = this.height;
        int panelW = Math.min(520, w - 40);
        int panelX = (w - panelW) / 2;
        int tableW = panelW - 22;

        gfx.centeredText(this.font, Component.translatable(K + "title"), w / 2, PANEL_Y, 0xFFFFFFAA);
        gfx.text(this.font,
            Component.translatable(K + "balance", I18n.amount(balance)), panelX, PANEL_Y, 0xFF00FF88);

        renderMainTabs(gfx, panelX, tableW, mouseX, mouseY);

        if (mainTab == MainTab.BROWSE) {
            renderBrowseTab(gfx, panelX, tableW, mouseX, mouseY);
        } else {
            renderSellTab(gfx, panelX, panelW, tableW, mouseX, mouseY);
        }

        if (statusTimer > 0) {
            statusTimer--;
            int alpha = Math.min(255, statusTimer * 8);
            int col   = (statusColor & 0x00FFFFFF) | (alpha << 24);
            if (alpha >= 4) {
                gfx.centeredText(this.font, statusMessage, w / 2, h - 10, col);
            }
        }

        super.extractRenderState(gfx, mouseX, mouseY, delta);
    }

    private void renderMainTabs(GuiGraphicsExtractor gfx, int panelX, int tableW, int mouseX, int mouseY) {
        int tabW = tableW / 2;
        Component[] labels = {
            Component.translatable(K + "tab.browse"),
            Component.translatable(K + "tab.sell")
        };
        MainTab[] tabs  = { MainTab.BROWSE, MainTab.SELL };

        for (int i = 0; i < 2; i++) {
            int tabX   = panelX + i * tabW;
            int thisW  = (i == 1) ? tableW - tabW : tabW;
            boolean active  = mainTab == tabs[i];
            boolean hovered = mouseX >= tabX && mouseX < tabX + thisW
                           && mouseY >= MAIN_TAB_Y && mouseY < MAIN_TAB_Y + MAIN_TAB_H;

            int bg = active  ? 0xFF3A5A3A
                   : hovered ? 0xFF2A3A2A
                   :           0xFF1A271A;
            int fg = active  ? 0xFF88FF88
                   : hovered ? 0xFFAACC88
                   :           0xFF557755;

            gfx.fill(tabX, MAIN_TAB_Y, tabX + thisW - 1, MAIN_TAB_Y + MAIN_TAB_H, bg);
            if (active) {
                gfx.fill(tabX, MAIN_TAB_Y + MAIN_TAB_H - 2,
                         tabX + thisW - 1, MAIN_TAB_Y + MAIN_TAB_H, 0xFF88FF88);
            }
            gfx.centeredText(this.font, labels[i], tabX + thisW / 2, MAIN_TAB_Y + 3, fg);
        }
    }

    private void renderBrowseTab(GuiGraphicsExtractor gfx, int panelX, int tableW, int mouseX, int mouseY) {
        renderCategoryTabs(gfx, panelX, tableW, mouseX, mouseY);

        gfx.fill(panelX, HEADER_Y, panelX + tableW, HEADER_Y + 14, 0xFF555555);
        gfx.text(this.font, Component.translatable(K + "col.seller"), panelX + 4,   HEADER_Y + 3, 0xFFFFFFFF);
        gfx.text(this.font, Component.translatable(K + "col.item"),   panelX + 130, HEADER_Y + 3, 0xFFFFFFFF);
        gfx.text(this.font, Component.translatable(K + "col.count"),  panelX + 280, HEADER_Y + 3, 0xFFFFFFFF);
        gfx.text(this.font, Component.translatable(K + "col.price"),  panelX + 330, HEADER_Y + 3, 0xFFFFFFFF);

        List<SyncListingsPayload.ListingDto> filtered = getFilteredListings();
        Component countText = ItemCategory.ALL.equals(selectedCategory)
            ? Component.translatable(K + "count", filtered.size())
            : Component.translatable(K + "count_filtered", filtered.size(), listings.size());
        gfx.text(this.font, countText, panelX + tableW - 60, HEADER_Y + 3, 0xFF888888);

        int end = Math.min(scrollOffset + ROWS_VISIBLE, filtered.size());
        for (int i = scrollOffset; i < end; i++) {
            var dto = filtered.get(i);
            int rowY = LIST_Y + (i - scrollOffset) * ROW_HEIGHT;
            int rowBg = (i % 2 == 0) ? 0xFF2A2A2A : 0xFF333333;
            gfx.fill(panelX, rowY, panelX + tableW, rowY + ROW_HEIGHT - 2, rowBg);

            gfx.text(this.font, truncate(dto.sellerNameComponent().getString(), 13), panelX + 4, rowY + 6, 0xFFCCCCCC);

            ItemStack icon = makeIconStack(dto.itemId(), dto.itemCount());
            gfx.item(icon, panelX + 110, rowY + 2);

            gfx.text(this.font, truncate(dto.itemNameComponent().getString(), 13), panelX + 130, rowY + 6, 0xFFFFFFFF);
            gfx.text(this.font, Component.literal("x" + dto.itemCount()),        panelX + 280, rowY + 6, 0xFFAAAAAA);
            gfx.text(this.font,
                Component.literal("$" + I18n.amount(dto.price())),               panelX + 330, rowY + 6, 0xFFFFDD44);

            int btnX = panelX + tableW - 45;
            boolean isOwn = isOwnListing(dto);
            boolean hovered = mouseX >= btnX && mouseX < btnX + 42
                           && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT - 2;

            if (isOwn) {
                gfx.fill(btnX, rowY + 1, btnX + 42, rowY + ROW_HEIGHT - 3,
                    hovered ? 0xFF550000 : 0xFF330000);
                gfx.centeredText(this.font, Component.translatable(K + "btn.cancel"),
                    btnX + 21, rowY + 6, hovered ? 0xFFFF8888 : 0xFFCC4444);
            } else {
                gfx.fill(btnX, rowY + 1, btnX + 42, rowY + ROW_HEIGHT - 3,
                    hovered ? 0xFF005500 : 0xFF003300);
                gfx.centeredText(this.font, Component.translatable(K + "btn.buy"),
                    btnX + 21, rowY + 6, hovered ? 0xFF88FF88 : 0xFF44CC44);
            }
        }
    }

    private void renderSellTab(GuiGraphicsExtractor gfx, int panelX, int panelW, int tableW,
                               int mouseX, int mouseY) {
        int baseY = MAIN_TAB_Y + MAIN_TAB_H + 8;

        gfx.fill(panelX, baseY, panelX + panelW, baseY + 50, 0xFF1A1A2E);
        gfx.text(this.font, Component.translatable(K + "held_item"), panelX + 4, baseY + 4, 0xFFAAAAFF);

        ItemStack held = ItemStack.EMPTY;
        if (this.minecraft != null && this.minecraft.player != null) {
            held = this.minecraft.player.getMainHandItem();
        }

        if (held.isEmpty()) {
            gfx.text(this.font, Component.translatable(K + "hold_item"),
                panelX + 24, baseY + 20, 0xFFFF6666);
        } else {
            gfx.item(held, panelX + 4, baseY + 20);
            gfx.text(this.font, held.getHoverName(),     panelX + 24, baseY + 22, 0xFFFFFFFF);
            gfx.text(this.font, Component.literal("x" + held.getCount()),   panelX + 24, baseY + 33, 0xFFAAAAAA);
        }

        int sellPanelY = baseY + 58;
        gfx.fill(panelX, sellPanelY, panelX + panelW, sellPanelY + 50, 0xFF1A1A2E);
        gfx.text(this.font, Component.translatable(K + "price_settings"),
            panelX + 4, sellPanelY + 4, 0xFFAAAAFF);

        if (priceBox != null) {
            Component feeStr = feePreviewText(priceBox.getValue());
            if (feeStr != null) {
                gfx.text(this.font, feeStr, panelX + 260, sellPanelY + 23, 0xFFFFAA44);
            }
        }

        int myListY = sellPanelY + 58;
        gfx.fill(panelX, myListY, panelX + panelW, myListY + 14, 0xFF444444);
        gfx.text(this.font, Component.translatable(K + "my_listings"),
            panelX + 4, myListY + 3, 0xFFCCCCCC);

        List<SyncListingsPayload.ListingDto> myListings = new ArrayList<>();
        for (var dto : listings) {
            if (isOwnListing(dto)) myListings.add(dto);
        }

        if (myListings.isEmpty()) {
            gfx.text(this.font, Component.translatable(K + "no_listings"),
                panelX + 4, myListY + 18, 0xFF666666);
        } else {
            for (int i = 0; i < myListings.size() && i < 3; i++) {
                var dto = myListings.get(i);
                int rowY = myListY + 14 + i * ROW_HEIGHT;
                int rowBg = (i % 2 == 0) ? 0xFF2A2A2A : 0xFF333333;
                gfx.fill(panelX, rowY, panelX + tableW, rowY + ROW_HEIGHT - 2, rowBg);

                ItemStack icon = makeIconStack(dto.itemId(), dto.itemCount());
                gfx.item(icon, panelX + 4, rowY + 2);
                gfx.text(this.font, truncate(dto.itemNameComponent().getString(), 15), panelX + 24, rowY + 6, 0xFFFFFFFF);
                gfx.text(this.font, Component.literal("x" + dto.itemCount()), panelX + 200, rowY + 6, 0xFFAAAAAA);
                gfx.text(this.font,
                    Component.literal("$" + I18n.amount(dto.price())), panelX + 240, rowY + 6, 0xFFFFDD44);

                int btnX = panelX + tableW - 45;
                boolean hovered = mouseX >= btnX && mouseX < btnX + 42
                               && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT - 2;
                gfx.fill(btnX, rowY + 1, btnX + 42, rowY + ROW_HEIGHT - 3,
                    hovered ? 0xFF550000 : 0xFF330000);
                gfx.centeredText(this.font, Component.translatable(K + "btn.cancel"),
                    btnX + 21, rowY + 6, hovered ? 0xFFFF8888 : 0xFFCC4444);
            }
        }
    }

    private void renderCategoryTabs(GuiGraphicsExtractor gfx, int panelX, int tableW, int mouseX, int mouseY) {
        String[] cats = ItemCategory.KEYS;
        int tabW = tableW / cats.length;

        for (int i = 0; i < cats.length; i++) {
            int tabX = panelX + i * tabW;
            int thisW = (i == cats.length - 1) ? tableW - tabW * (cats.length - 1) : tabW;

            boolean active  = cats[i].equals(selectedCategory);
            boolean hovered = mouseX >= tabX && mouseX < tabX + thisW
                           && mouseY >= TAB_Y && mouseY < TAB_Y + TAB_H;

            int bg = active  ? 0xFF446688
                   : hovered ? 0xFF334455
                   :           0xFF222233;
            int fg = active  ? 0xFFFFDD44
                   : hovered ? 0xFFCCCCCC
                   :           0xFF888888;

            gfx.fill(tabX, TAB_Y, tabX + thisW - 1, TAB_Y + TAB_H, bg);
            if (active) {
                gfx.fill(tabX, TAB_Y + TAB_H - 2, tabX + thisW - 1, TAB_Y + TAB_H, 0xFFFFDD44);
            }
            gfx.centeredText(this.font,
                Component.translatable(ItemCategory.translationKey(cats[i])),
                tabX + thisW / 2, TAB_Y + 2, fg);
        }
    }

    // ---- 入力処理 (NeoForge 26.x: MouseButtonEvent) ----

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean inside) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();

        if (button == 0) {
            int w = this.width;
            int panelW = Math.min(520, w - 40);
            int panelX = (w - panelW) / 2;
            int tableW = panelW - 22;

            if (mouseY >= MAIN_TAB_Y && mouseY < MAIN_TAB_Y + MAIN_TAB_H) {
                int tabW = tableW / 2;
                if (mouseX >= panelX && mouseX < panelX + tabW) {
                    if (mainTab != MainTab.BROWSE) {
                        mainTab = MainTab.BROWSE;
                        rebuildWidgets();
                    }
                    return true;
                } else if (mouseX >= panelX + tabW && mouseX < panelX + tableW) {
                    if (mainTab != MainTab.SELL) {
                        mainTab = MainTab.SELL;
                        rebuildWidgets();
                    }
                    return true;
                }
            }

            if (mainTab == MainTab.BROWSE) {
                String[] cats = ItemCategory.KEYS;
                int tabW = tableW / cats.length;
                if (mouseY >= TAB_Y && mouseY < TAB_Y + TAB_H) {
                    for (int i = 0; i < cats.length; i++) {
                        int tabX = panelX + i * tabW;
                        int thisW = (i == cats.length - 1) ? tableW - tabW * (cats.length - 1) : tabW;
                        if (mouseX >= tabX && mouseX < tabX + thisW) {
                            selectedCategory = cats[i];
                            scrollOffset = 0;
                            return true;
                        }
                    }
                }

                int btnX = panelX + tableW - 45;
                List<SyncListingsPayload.ListingDto> filtered = getFilteredListings();
                int end = Math.min(scrollOffset + ROWS_VISIBLE, filtered.size());
                for (int i = scrollOffset; i < end; i++) {
                    int rowY = LIST_Y + (i - scrollOffset) * ROW_HEIGHT;
                    if (mouseX >= btnX && mouseX < btnX + 42
                     && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT - 2) {
                        var dto = filtered.get(i);
                        if (isOwnListing(dto)) {
                            doCancel(dto.listingId());
                        } else {
                            doBuy(dto.listingId());
                        }
                        return true;
                    }
                }

            } else {
                int baseY = MAIN_TAB_Y + MAIN_TAB_H + 8;
                int sellPanelY = baseY + 58;
                int myListY = sellPanelY + 58;

                List<SyncListingsPayload.ListingDto> myListings = new ArrayList<>();
                for (var dto : listings) {
                    if (isOwnListing(dto)) myListings.add(dto);
                }

                int btnX = panelX + tableW - 45;
                for (int i = 0; i < myListings.size() && i < 3; i++) {
                    int rowY = myListY + 14 + i * ROW_HEIGHT;
                    if (mouseX >= btnX && mouseX < btnX + 42
                     && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT - 2) {
                        doCancel(myListings.get(i).listingId());
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(event, inside);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mainTab == MainTab.BROWSE) {
            int max = Math.max(0, getFilteredListings().size() - ROWS_VISIBLE);
            if (scrollY > 0) scrollOffset = Math.max(0, scrollOffset - 1);
            else             scrollOffset = Math.min(max, scrollOffset + 1);
            return true;
        }
        return false;
    }

    // ---- ネットワーク ----

    private void doBuy(UUID listingId) {
        ClientPacketDistributor.sendToServer(new BuyPayload(listingId));
    }

    private void doCancel(UUID listingId) {
        ClientPacketDistributor.sendToServer(new CancelListingPayload(listingId));
    }

    private void doSell() {
        if (priceBox == null) return;
        String txt = priceBox.getValue().trim();
        if (txt.isEmpty()) return;
        try {
            long price = Long.parseLong(txt);
            if (price <= 0) return;
            ClientPacketDistributor.sendToServer(new SellPayload(price));
            priceBox.setValue("");
        } catch (NumberFormatException ignored) {}
    }

    // ---- データ更新 ----

    public void updateListings(List<SyncListingsPayload.ListingDto> newListings, long newBalance) {
        this.listings = new ArrayList<>(newListings);
        this.balance = newBalance;
        int max = Math.max(0, getFilteredListings().size() - ROWS_VISIBLE);
        this.scrollOffset = Math.min(scrollOffset, max);
    }

    // ---- ユーティリティ ----

    private ItemStack makeIconStack(String itemId, int count) {
        try {
            var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(itemId));
            return new ItemStack(item, count);
        } catch (Exception e) {
            return ItemStack.EMPTY;
        }
    }

    public void showStatus(Component msg, int color) {
        statusMessage = msg;
        statusColor   = color;
        statusTimer   = 80;
    }

    @Override
    public boolean isPauseScreen() { return false; }

    private String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }

    /** 手数料プレビュー（クライアント側計算） */
    private Component feePreviewText(String input) {
        if (input.isEmpty()) return null;
        try {
            long price = Long.parseLong(input);
            if (price <= 0) return null;
            long fee = Math.max(1L, Math.round(price * 0.05));
            return Component.translatable(K + "fee", I18n.amount(fee));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
