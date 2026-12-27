package com.example.fleamarket.item;

import com.example.fleamarket.command.MarketCommand;
import com.example.fleamarket.util.I18n;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/**
 * おみせのベル: 右クリックでフリーマーケット画面を開く。
 * 開く処理は /market open と同じ（OpenMarketPayload 送信 + 出品同期）。
 * 右クリックしても消費しない。
 */
public class ShopBellItem extends Item {

    public ShopBellItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            MarketCommand.openMarket(sp);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack itemStack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> builder, TooltipFlag tooltipFlag) {
        builder.accept(I18n.tr("tooltip.fleamarket.shop_bell.1").withStyle(ChatFormatting.GRAY));
        builder.accept(I18n.tr("tooltip.fleamarket.shop_bell.2",
            Component.keybind("key.fleamarket.open_market")).withStyle(ChatFormatting.DARK_GRAY));
    }
}
