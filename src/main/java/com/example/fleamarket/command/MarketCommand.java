package com.example.fleamarket.command;

import com.example.fleamarket.data.MarketSavedData;
import com.example.fleamarket.network.ModNetwork;
import com.example.fleamarket.network.payload.OpenMarketPayload;
import com.example.fleamarket.util.I18n;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.LongArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

public class MarketCommand {

    /**
     * フリーマーケット画面を開く共通処理。
     * /market open・おみせのベルの右クリック・キー入力（C→S要求）のすべてがここを通る。
     */
    public static void openMarket(ServerPlayer sp) {
        PacketDistributor.sendToPlayer(sp, new OpenMarketPayload());
        MarketSavedData data = MarketSavedData.get(sp.level());
        ModNetwork.syncListingsToPlayer(sp, data);
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("market")

            // /market open
            .then(Commands.literal("open")
                .executes(ctx -> {
                    if (!(ctx.getSource().getEntity() instanceof ServerPlayer sp)) return 0;
                    openMarket(sp);
                    return 1;
                })
            )

            // /market balance
            .then(Commands.literal("balance")
                .executes(ctx -> {
                    if (!(ctx.getSource().getEntity() instanceof ServerPlayer sp)) return 0;
                    MarketSavedData data = MarketSavedData.get(sp.level());
                    long bal = data.getBalance(sp.getUUID());
                    sp.sendSystemMessage(I18n.tr("command.fleamarket.balance", I18n.amount(bal)));
                    return 1;
                })
            )

            // /market give <amount>  ← デバッグ用（OP専用）
            .then(Commands.literal("give")
                .requires(source -> source.permissions().hasPermission(
                    net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER))
                .then(Commands.argument("amount", LongArgumentType.longArg(1))
                    .executes(ctx -> {
                        if (!(ctx.getSource().getEntity() instanceof ServerPlayer sp)) return 0;
                        long amount = LongArgumentType.getLong(ctx, "amount");
                        MarketSavedData data = MarketSavedData.get(sp.level());
                        data.addBalance(sp.getUUID(), amount);
                        sp.sendSystemMessage(I18n.tr("command.fleamarket.give",
                            I18n.amount(amount), I18n.amount(data.getBalance(sp.getUUID()))));
                        return 1;
                    })
                )
            )
        );
    }
}
