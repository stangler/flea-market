package com.example.fleamarket.client;

import com.example.fleamarket.market.SellRules;
import com.example.fleamarket.network.ModNetwork;
import com.example.fleamarket.network.payload.BuyPayload;
import com.example.fleamarket.network.payload.CancelListingPayload;
import com.example.fleamarket.network.payload.SellPayload;
import com.example.fleamarket.network.payload.SyncListingsPayload;
import com.example.fleamarket.util.I18n;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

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

    // ---- 出品タブ レイアウト ----
    private static final int SLOT_SIZE    = 18;
    private static final int SLOT_COLS    = 9;
    private static final int SLOT_GAP     = 2;
    private static final int HOTBAR_GAP   = 6;
    private static final int HINT_H       = 12;
    private static final int SELECTED_H   = 26;
    private static final int PRICE_H      = 44;
    private static final int MY_LIST_ROWS = 3;

    /** 持ち物グリッドの高さ（メイン3行 + 間隔 + ホットバー1行） */
    private static final int GRID_H = 4 * SLOT_SIZE + 3 * SLOT_GAP + HOTBAR_GAP;

    /** グリッド幅（9列） */
    private static final int GRID_W = SLOT_COLS * SLOT_SIZE + (SLOT_COLS - 1) * SLOT_GAP;

    /** 右カラム左端（パネル左端からの相対 X） */
    private static final int RIGHT_COL_OFFSET = 8 + GRID_W + 12;

    /** これ未満のパネル幅では2カラムにせず、持ち物一覧と出品フォームを切り替える */
    private static final int MIN_TWO_COL_WIDTH = RIGHT_COL_OFFSET + 170;

    private String selectedCategory = ItemCategory.ALL;

    private String statusMessage = null;
    private int    statusColor   = 0xFFFFFFFF;
    private int    statusTimer   = 0;

    private Button scrollUpBtn;
    private Button scrollDownBtn;

    private EditBox priceBox;
    private Button sellButton;
    /** 狭い画面用: 持ち物一覧 ⇄ 出品フォーム の切り替えボタン */
    private Button pickBackButton;

    /** 選んだインベントリスロット番号（-1 = 未選択）。Player インベントリ番号そのまま。 */
    private int selectedSlot = -1;

    /** 狭い画面: 持ち物一覧と出品フォームを切り替えて表示する */
    private boolean narrow = false;
    /** 狭い画面で持ち物一覧を表示中か */
    private boolean narrowGridView = false;

    public FleaMarketScreen() {
        super(Component.translatable(K + "title"));
    }

    @Override
    protected void init() {
        super.init();
        // 画面を開いた時点でウィジェットを配置する。
        // rebuildWidgets() のオーバーライドは init() を呼ばないので再帰しない。
        rebuildWidgets();
    }

    @Override
    protected void rebuildWidgets() {
        this.clearWidgets();

        int w = this.width;
        int panelW = Math.min(520, w - 40);
        int panelX = (w - panelW) / 2;

        narrow = panelW < MIN_TWO_COL_WIDTH;

        if (mainTab == MainTab.BROWSE) {
            priceBox = null;
            sellButton = null;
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

        } else if (narrow) {
            // 狭い画面: 持ち物一覧 ↔ 出品フォーム を切り替え
            priceBox = null;
            sellButton = null;

            if (narrowGridView) {
                pickBackButton = Button.builder(
                    Component.translatable(K + "btn.back"),
                    btn -> { narrowGridView = false; rebuildWidgets(); }
                ).bounds(panelX + panelW - 64, sellBaseY() - 2, 60, 16).build();
                this.addRenderableWidget(pickBackButton);
            } else {
                pickBackButton = Button.builder(
                    Component.translatable(K + "btn.pick_item"),
                    btn -> { narrowGridView = true; rebuildWidgets(); }
                ).bounds(panelX + panelW - 74, sellBaseY() - 2, 70, 16).build();
                this.addRenderableWidget(pickBackButton);
                buildPriceWidgets(panelX + 4, panelW - 8);
            }
        } else {
            priceBox = null;
            sellButton = null;
            pickBackButton = null;
            buildPriceWidgets(rightX(), rightW());
        }
    }

    /** 価格入力と出品ボタンを配置する（x / width は配置領域） */
    private void buildPriceWidgets(int x, int width) {
        int priceY = pricePanelY();

        priceBox = new EditBox(this.font,
            x + 4, priceY + 20, 88, 18,
            Component.translatable(K + "price_label"));
        priceBox.setMaxLength(10);
        priceBox.setHint(Component.translatable(K + "price_hint"));
        priceBox.setFilter(s -> s.isEmpty() || s.matches("\\d+"));
        priceBox.setResponder(s -> updateSellButtonState());
        this.addRenderableWidget(priceBox);

        sellButton = Button.builder(
            Component.translatable(K + "sell_button"),
            btn -> doSell()
        ).bounds(x + width - 84, priceY + 19, 80, 20).build();
        this.addRenderableWidget(sellButton);

        updateSellButtonState();
    }

    // ---- 出品タブ 座標計算 ----
    // 左カラム: 持ち物グリッド / 右カラム: 選択中 + 価格 + 自分の出品

    /** 出品タブの上端（案内文の Y） */
    private int sellBaseY() {
        return MAIN_TAB_Y + MAIN_TAB_H + 6;
    }

    /** 狭い画面の内容開始 Y（案内文 + 切り替えボタン行の下） */
    private int narrowContentTop() {
        return sellBaseY() + HINT_H + 16;
    }

    /** 持ち物グリッド上端 */
    private int gridTop() {
        return narrow ? narrowContentTop() : sellBaseY() + HINT_H + 2;
    }

    /** 持ち物グリッドの左端（パネル左端基準） */
    private int gridLeft() {
        return panelX() + 6;
    }

    /** 右カラム左端 */
    private int rightX() {
        return panelX() + RIGHT_COL_OFFSET;
    }

    /** 右カラム幅 */
    private int rightW() {
        return panelX() + panelW() - 4 - rightX();
    }

    /** 出品フォーム領域の左端（狭い画面では全幅） */
    private int formX() {
        return (narrow && !narrowGridView) ? panelX() + 4 : rightX();
    }

    /** 出品フォーム領域の幅（狭い画面では全幅） */
    private int formW() {
        return (narrow && !narrowGridView) ? panelW() - 8 : rightW();
    }

    /** 自分の出品の取消ボタン X */
    private int myListBtnX() {
        return formX() + formW() - 44;
    }

    /** 選択中アイテム表示パネルの上端 */
    private int selectedPanelY() {
        // 狭い画面の出品フォームでは持ち物一覧が無いので案内文の下から始める
        if (narrow && !narrowGridView) {
            return narrowContentTop();
        }
        return sellBaseY();
    }

    /** 価格設定パネルの上端 */
    private int pricePanelY() {
        return selectedPanelY() + SELECTED_H + 6;
    }

    /** 自分の出品リストの上端 */
    private int myListY() {
        return pricePanelY() + PRICE_H + 6;
    }

    private int panelX() {
        int w = this.width;
        int panelW = Math.min(520, w - 40);
        return (w - panelW) / 2;
    }

    private int panelW() {
        return Math.min(520, this.width - 40);
    }

    /** 表示順 index (0..35) の画面上の X */
    private int slotX(int index) {
        return gridLeft() + (index % SLOT_COLS) * (SLOT_SIZE + SLOT_GAP);
    }

    /** 表示順 index (0..35) の画面上の Y */
    private int slotY(int index) {
        if (index < 27) {
            return gridTop() + (index / SLOT_COLS) * (SLOT_SIZE + SLOT_GAP);
        }
        return gridTop() + 3 * (SLOT_SIZE + SLOT_GAP) + HOTBAR_GAP;
    }

    /** 表示順 index (0..35) → 実際のインベントリスロット番号 */
    private static int displayToInventorySlot(int index) {
        return index < 27 ? 9 + index : index - 27;
    }

    private ItemStack playerStack(int inventorySlot) {
        if (this.minecraft == null || this.minecraft.player == null) return ItemStack.EMPTY;
        return this.minecraft.player.getInventory().getItem(inventorySlot);
    }

    private ItemStack selectedStack() {
        if (selectedSlot < 0 || !SellRules.isSlotInRange(selectedSlot)) return ItemStack.EMPTY;
        return playerStack(selectedSlot);
    }

    private void updateSellButtonState() {
        if (sellButton == null) return;
        boolean hasItem = SellRules.isSellable(selectedStack());
        boolean hasPrice = priceBox != null && !priceBox.getValue().trim().isEmpty();
        sellButton.active = hasItem && hasPrice;
    }

    @Override
    public void tick() {
        if (priceBox != null) priceBox.tick();
        // 選択中スロットの中身が変わってもボタンの状態を合わせる
        updateSellButtonState();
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

    // ---- 描画 ----

    @Override
    public void render(GuiGraphics gfx, int mouseX, int mouseY, float delta) {
        gfx.fill(0, 0, this.width, this.height, 0xC0101018);

        int w = this.width;
        int h = this.height;
        int panelX = panelX();
        int panelW = panelW();
        int tableW = panelW - 22;

        gfx.drawCenteredString(this.font, Component.translatable(K + "title"), w / 2, PANEL_Y, 0xFFFFFFAA);
        gfx.drawString(this.font,
            Component.translatable(K + "balance", I18n.amount(balance)), panelX, PANEL_Y, 0xFF00FF88);

        renderMainTabs(gfx, panelX, tableW, mouseX, mouseY);

        if (mainTab == MainTab.BROWSE) {
            renderBrowseTab(gfx, panelX, tableW, mouseX, mouseY);
        } else {
            renderSellTab(gfx, panelX, panelW, tableW, mouseX, mouseY);
        }

        if (statusTimer > 0 && statusMessage != null) {
            statusTimer--;
            int alpha = Math.min(255, statusTimer * 8);
            int col   = (statusColor & 0x00FFFFFF) | (alpha << 24);
            if (alpha >= 4) {
                gfx.drawCenteredString(this.font, statusMessage, w / 2, h - 10, col);
            }
        }

        super.render(gfx, mouseX, mouseY, delta);
    }

    private void renderMainTabs(GuiGraphics gfx, int panelX, int tableW, int mouseX, int mouseY) {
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
            gfx.drawCenteredString(this.font, labels[i], tabX + thisW / 2, MAIN_TAB_Y + 3, fg);
        }
    }

    private void renderBrowseTab(GuiGraphics gfx, int panelX, int tableW, int mouseX, int mouseY) {
        renderCategoryTabs(gfx, panelX, tableW, mouseX, mouseY);

        gfx.fill(panelX, HEADER_Y, panelX + tableW, HEADER_Y + 14, 0xFF555555);
        gfx.drawString(this.font, Component.translatable(K + "col.seller"), panelX + 4,   HEADER_Y + 3, 0xFFFFFFFF);
        gfx.drawString(this.font, Component.translatable(K + "col.item"),   panelX + 130, HEADER_Y + 3, 0xFFFFFFFF);
        gfx.drawString(this.font, Component.translatable(K + "col.count"),  panelX + 280, HEADER_Y + 3, 0xFFFFFFFF);
        gfx.drawString(this.font, Component.translatable(K + "col.price"),  panelX + 330, HEADER_Y + 3, 0xFFFFFFFF);

        List<SyncListingsPayload.ListingDto> filtered = getFilteredListings();
        Component countText = ItemCategory.ALL.equals(selectedCategory)
            ? Component.translatable(K + "count", filtered.size())
            : Component.translatable(K + "count_filtered", filtered.size(), listings.size());
        gfx.drawString(this.font, countText, panelX + tableW - 60, HEADER_Y + 3, 0xFF888888);

        int end = Math.min(scrollOffset + ROWS_VISIBLE, filtered.size());
        for (int i = scrollOffset; i < end; i++) {
            var dto = filtered.get(i);
            int rowY = LIST_Y + (i - scrollOffset) * ROW_HEIGHT;
            int rowBg = (i % 2 == 0) ? 0xFF2A2A2A : 0xFF333333;
            gfx.fill(panelX, rowY, panelX + tableW, rowY + ROW_HEIGHT - 2, rowBg);

            gfx.drawString(this.font, truncate(dto.sellerNameComponent().getString(), 13), panelX + 4, rowY + 6, 0xFFCCCCCC);

            ItemStack icon = makeIconStack(dto.itemId(), dto.itemCount());
            gfx.renderItem(icon, panelX + 110, rowY + 2);

            gfx.drawString(this.font, truncate(dto.itemNameComponent().getString(), 13), panelX + 130, rowY + 6, 0xFFFFFFFF);
            gfx.drawString(this.font, "x" + dto.itemCount(),        panelX + 280, rowY + 6, 0xFFAAAAAA);
            gfx.drawString(this.font,
                "$" + I18n.amount(dto.price()),                        panelX + 330, rowY + 6, 0xFFFFDD44);

            int btnX = panelX + tableW - 45;
            boolean isOwn = isOwnListing(dto);
            boolean hovered = mouseX >= btnX && mouseX < btnX + 42
                           && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT - 2;

            if (isOwn) {
                gfx.fill(btnX, rowY + 1, btnX + 42, rowY + ROW_HEIGHT - 3,
                    hovered ? 0xFF550000 : 0xFF330000);
                gfx.drawCenteredString(this.font, Component.translatable(K + "btn.cancel"),
                    btnX + 21, rowY + 6, hovered ? 0xFFFF8888 : 0xFFCC4444);
            } else {
                gfx.fill(btnX, rowY + 1, btnX + 42, rowY + ROW_HEIGHT - 3,
                    hovered ? 0xFF005500 : 0xFF003300);
                gfx.drawCenteredString(this.font, Component.translatable(K + "btn.buy"),
                    btnX + 21, rowY + 6, hovered ? 0xFF88FF88 : 0xFF44CC44);
            }
        }
    }

    private void renderSellTab(GuiGraphics gfx, int panelX, int panelW, int tableW,
                               int mouseX, int mouseY) {
        if (narrow && narrowGridView) {
            // 狭い画面の持ち物一覧
            gfx.drawString(this.font, Component.translatable(K + "pick_item_hint"),
                panelX + 4, sellBaseY(), 0xFFFFDD44);
            renderInventoryGrid(gfx, mouseX, mouseY);
            return;
        }

        // 案内文
        gfx.drawString(this.font, Component.translatable(K + "pick_item_hint"),
            panelX + 4, sellBaseY(), 0xFFFFDD44);

        if (!narrow) {
            renderInventoryGrid(gfx, mouseX, mouseY);
        }

        boolean fullWidth = narrow && !narrowGridView;
        int rx = fullWidth ? panelX + 4 : rightX();
        int rw = fullWidth ? panelW - 8 : rightW();

        // 選択中アイテム
        int selY = selectedPanelY();
        gfx.fill(rx, selY, rx + rw, selY + SELECTED_H, 0xFF1A1A2E);
        gfx.drawString(this.font, Component.translatable(K + "selected_label"),
            rx + 4, selY + 3, 0xFFAAAAFF);
        ItemStack chosen = selectedStack();
        if (chosen.isEmpty()) {
            gfx.drawString(this.font, Component.translatable(K + "no_item_selected"),
                rx + 4, selY + 15, 0xFF8888AA);
        } else {
            gfx.renderItem(chosen, rx + 4, selY + 13);
            gfx.renderItemDecorations(this.font, chosen, rx + 4, selY + 13);
            gfx.drawString(this.font, truncate(chosen.getHoverName().getString(), 12),
                rx + 25, selY + 13, 0xFFFFFFFF);
            gfx.drawString(this.font,
                Component.translatable(K + "selected_count", chosen.getCount()),
                rx + 25, selY + 23, 0xFFAAAAAA);
        }

        // 価格設定
        int priceY = pricePanelY();
        gfx.fill(rx, priceY, rx + rw, priceY + PRICE_H, 0xFF1A1A2E);
        gfx.drawString(this.font, Component.translatable(K + "price_settings"),
            rx + 4, priceY + 3, 0xFFAAAAFF);

        if (priceBox != null) {
            Component feeStr = feePreviewText(priceBox.getValue());
            if (feeStr != null) {
                gfx.drawString(this.font, feeStr, rx + 4, priceY + 25, 0xFFFFAA44);
            }
        }
        if (sellButton != null && !sellButton.active) {
            gfx.drawString(this.font, Component.translatable(K + "sell_disabled_hint"),
                rx + 4, priceY + PRICE_H - 9, 0xFF777777);
        }

        // 自分の出品
        int myY = myListY();
        gfx.fill(formX(), myY, formX() + formW(), myY + 14, 0xFF444444);
        gfx.drawString(this.font, Component.translatable(K + "my_listings"),
            rx + 4, myY + 3, 0xFFCCCCCC);

        List<SyncListingsPayload.ListingDto> myListings = new ArrayList<>();
        for (var dto : listings) {
            if (isOwnListing(dto)) myListings.add(dto);
        }

        if (myListings.isEmpty()) {
            gfx.drawString(this.font, Component.translatable(K + "no_listings"),
                rx + 4, myY + 18, 0xFF666666);
        } else {
            for (int i = 0; i < myListings.size() && i < MY_LIST_ROWS; i++) {
                var dto = myListings.get(i);
                int rowY = myY + 14 + i * ROW_HEIGHT;
                int rowBg = (i % 2 == 0) ? 0xFF2A2A2A : 0xFF333333;
                gfx.fill(rx, rowY, rx + rw, rowY + ROW_HEIGHT - 2, rowBg);

                ItemStack icon = makeIconStack(dto.itemId(), dto.itemCount());
                gfx.renderItem(icon, rx + 2, rowY + 2);
                gfx.drawString(this.font, truncate(dto.itemNameComponent().getString(), 9),
                    rx + 22, rowY + 6, 0xFFFFFFFF);
                gfx.drawString(this.font,
                    Component.literal("$" + I18n.amount(dto.price())), rx + 105, rowY + 6, 0xFFFFDD44);

                int btnX = myListBtnX();
                boolean hovered = mouseX >= btnX && mouseX < btnX + 42
                               && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT - 2;
                gfx.fill(btnX, rowY + 1, btnX + 42, rowY + ROW_HEIGHT - 3,
                    hovered ? 0xFF550000 : 0xFF330000);
                gfx.drawCenteredString(this.font, Component.translatable(K + "btn.cancel"),
                    btnX + 21, rowY + 6, hovered ? 0xFFFF8888 : 0xFFCC4444);
            }
        }
    }

    /** 持ち物グリッド（メイン27 + ホットバー9）。出品不可アイテムは暗く表示。 */
    private void renderInventoryGrid(GuiGraphics gfx, int mouseX, int mouseY) {
        int top = gridTop();
        gfx.fill(gridLeft() - 2, top - 3, gridLeft() + GRID_W + 2, top + GRID_H + 16, 0xFF15151F);

        ItemStack hoveredStack = ItemStack.EMPTY;

        for (int i = 0; i < SellRules.SELLABLE_SLOT_COUNT; i++) {
            int invSlot = displayToInventorySlot(i);
            int x = slotX(i);
            int y = slotY(i);
            ItemStack stack = playerStack(invSlot);

            gfx.fill(x, y, x + SLOT_SIZE, y + SLOT_SIZE, 0xFF2B2B38);

            boolean hovered = mouseX >= x && mouseX < x + SLOT_SIZE
                           && mouseY >= y && mouseY < y + SLOT_SIZE;
            boolean selected = invSlot == selectedSlot;
            boolean sellable = SellRules.isSellable(stack);

            if (selected) {
                gfx.fill(x, y, x + SLOT_SIZE, y + SLOT_SIZE, 0xFF2E5A2E);
            } else if (hovered && sellable) {
                gfx.fill(x, y, x + SLOT_SIZE, y + SLOT_SIZE, 0xFF3A4A3A);
            }

            if (!stack.isEmpty()) {
                gfx.renderItem(stack, x + 1, y + 1);
                gfx.renderItemDecorations(this.font, stack, x + 1, y + 1);
                if (!sellable) {
                    // 出品不可: 暗くする（アイテムより手前に描く）
                    gfx.pose().pushPose();
                    gfx.pose().translate(0, 0, 250);
                    gfx.fill(x, y, x + SLOT_SIZE, y + SLOT_SIZE, 0xB0000000);
                    gfx.pose().popPose();
                }
            }

            gfx.pose().pushPose();
            gfx.pose().translate(0, 0, 260);
            if (selected) {
                gfx.renderOutline(x, y, SLOT_SIZE, SLOT_SIZE, 0xFF88FF88);
            } else if (!stack.isEmpty() && !sellable) {
                gfx.renderOutline(x, y, SLOT_SIZE, SLOT_SIZE, 0xFF662222);
            }
            gfx.pose().popPose();

            if (hovered && !stack.isEmpty()) {
                hoveredStack = stack;
            }
        }

        // マウスを乗せたアイテムの名前（出品不可なら理由も出す）
        if (!hoveredStack.isEmpty()) {
            List<Component> tip = new ArrayList<>(Screen.getTooltipFromItem(this.minecraft, hoveredStack));
            if (!SellRules.isSellable(hoveredStack)) {
                tip.add(Component.translatable(K + "item_not_sellable")
                    .withStyle(net.minecraft.ChatFormatting.RED));
            }
            gfx.renderTooltip(this.font, tip,
                hoveredStack.getTooltipImage(), mouseX, mouseY);
        }

        // 持ち物リストの見出し
        gfx.drawString(this.font, Component.translatable(K + "inventory_label"),
            gridLeft(), top + GRID_H + 7, 0xFF7777AA);
    }

    private void renderCategoryTabs(GuiGraphics gfx, int panelX, int tableW, int mouseX, int mouseY) {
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
            gfx.drawCenteredString(this.font,
                Component.translatable(ItemCategory.translationKey(cats[i])),
                tabX + thisW / 2, TAB_Y + 2, fg);
        }
    }

    // ---- 入力処理 ----

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int panelX = panelX();
            int tableW = panelW() - 22;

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
                boolean gridVisible = !narrow || narrowGridView;
                // 持ち物グリッドのクリック
                for (int i = 0; gridVisible && i < SellRules.SELLABLE_SLOT_COUNT; i++) {
                    int x = slotX(i);
                    int y = slotY(i);
                    if (mouseX >= x && mouseX < x + SLOT_SIZE
                     && mouseY >= y && mouseY < y + SLOT_SIZE) {
                        int invSlot = displayToInventorySlot(i);
                        ItemStack stack = playerStack(invSlot);
                        if (stack.isEmpty()) {
                            return true;   // 空きスロットは無視
                        }
                        if (!SellRules.isSellable(stack)) {
                            showStatus(Component.translatable(K + "item_not_sellable").getString(), 0xFFFF6666);
                            return true;
                        }
                        // 同じスロットを再クリックで選択解除
                        selectedSlot = (selectedSlot == invSlot) ? -1 : invSlot;
                        // 狭い画面では選んだら出品フォームに戻る
                        if (narrow && narrowGridView) {
                            narrowGridView = false;
                            rebuildWidgets();
                        } else {
                            updateSellButtonState();
                        }
                        return true;
                    }
                }

                // 自分の出品の取消（狭い画面の持ち物一覧表示中は出品リストが無いので対象外）
                if (narrow && narrowGridView) {
                    return super.mouseClicked(mouseX, mouseY, button);
                }
                int myY = myListY();
                List<SyncListingsPayload.ListingDto> myListings = new ArrayList<>();
                for (var dto : listings) {
                    if (isOwnListing(dto)) myListings.add(dto);
                }

                int btnX = myListBtnX();
                for (int i = 0; i < myListings.size() && i < MY_LIST_ROWS; i++) {
                    int rowY = myY + 14 + i * ROW_HEIGHT;
                    if (mouseX >= btnX && mouseX < btnX + 42
                     && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT - 2) {
                        doCancel(myListings.get(i).listingId());
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (mainTab == MainTab.BROWSE) {
            int max = Math.max(0, getFilteredListings().size() - ROWS_VISIBLE);
            if (delta > 0) scrollOffset = Math.max(0, scrollOffset - 1);
            else           scrollOffset = Math.min(max, scrollOffset + 1);
            return true;
        }
        return false;
    }

    // ---- ネットワーク ----

    private void doBuy(UUID listingId) {
        ModNetwork.sendToServer(new BuyPayload(listingId));
    }

    private void doCancel(UUID listingId) {
        ModNetwork.sendToServer(new CancelListingPayload(listingId));
    }

    private void doSell() {
        if (priceBox == null) return;
        if (!SellRules.isSellable(selectedStack())) {
            showStatus(Component.translatable(K + "no_item_selected").getString(), 0xFFFF6666);
            return;
        }
        String txt = priceBox.getValue().trim();
        if (txt.isEmpty()) return;
        try {
            long price = Long.parseLong(txt);
            if (price <= 0) return;
            ModNetwork.sendToServer(new SellPayload(selectedSlot, price));
            selectedSlot = -1;
            priceBox.setValue("");
            updateSellButtonState();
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
            var item = BuiltInRegistries.ITEM.get(new ResourceLocation(itemId));
            return new ItemStack(item, count);
        } catch (Exception e) {
            return ItemStack.EMPTY;
        }
    }

    public void showStatus(String msg, int color) {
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
