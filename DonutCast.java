package dev.donutcast;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import dev.donutcast.core.Auction;
import dev.donutcast.core.Ledger;
import dev.donutcast.core.Money;
import dev.donutcast.core.Payment;
import dev.donutcast.core.PaymentParser;
import dev.donutcast.ui.Hud;
import dev.donutcast.ui.MenuScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.math.BigDecimal;

public final class DonutCast implements ClientModInitializer {
    public static final String ID = "donutcast";

    public static Config config;
    public static PaymentParser parser;
    public static final Ledger ledger = new Ledger();
    public static Auction auction;
    public static ItemStack auctionItem = ItemStack.EMPTY;
    public static KeyMapping menuKey;
    public static KeyMapping auctionKey;

    public static String t(String thai, String english) {
        return config.thai ? thai : english;
    }

    public static BigDecimal money(String text, String fallback) {
        BigDecimal v = Money.parse(text);
        return v != null ? v : Money.parse(fallback);
    }

    @Override
    public void onInitializeClient() {
        config = Config.load();
        parser = new PaymentParser(config.incomingPatterns, config.outgoingPatterns);

        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(ID, "main"));
        menuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.donutcast.settings",
                InputConstants.Type.KEYBOARD, InputConstants.KEY_J, category));
        auctionKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.donutcast.auction",
                InputConstants.Type.KEYBOARD, InputConstants.KEY_K, category));

        // parsing happens here so that the added buttons never reach the parser
        ClientReceiveMessageEvents.MODIFY_GAME.register((message, overlay) -> {
            if (overlay) return message;
            String text = PaymentParser.clean(message.getString());
            Payment payment = parser.parse(text);
            if (payment == null) return message;
            Ledger.Entry entry = onPayment(payment);
            if (!config.chatHighlight && !(config.chatButtons && entry != null)) return message;
            return Chat.decorate(text, parser.spans(text), payment, entry);
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) -> dispatcher.register(
                ClientCommands.literal("dcpay")
                        .then(ClientCommands.literal("x2").then(ClientCommands.argument("id", IntegerArgumentType.integer())
                                .executes(c -> choose(IntegerArgumentType.getInteger(c, "id"), Ledger.Choice.DOUBLE))))
                        .then(ClientCommands.literal("tie").then(ClientCommands.argument("id", IntegerArgumentType.integer())
                                .executes(c -> choose(IntegerArgumentType.getInteger(c, "id"), Ledger.Choice.TIE))))
                        .then(ClientCommands.literal("lose").then(ClientCommands.argument("id", IntegerArgumentType.integer())
                                .executes(c -> choose(IntegerArgumentType.getInteger(c, "id"), Ledger.Choice.LOSE))))));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (auction != null) auction.tick(System.currentTimeMillis());
            while (menuKey.consumeClick()) client.gui.setScreen(new MenuScreen(MenuScreen.Page.HOME));
            while (auctionKey.consumeClick()) client.gui.setScreen(new MenuScreen(MenuScreen.Page.AUCTION));
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(ID, "hud"), (g, delta) -> Hud.draw(g));
    }

    public static int choose(int id, Ledger.Choice choice) {
        Ledger.Entry e = ledger.find(id);
        Minecraft client = Minecraft.getInstance();
        if (e == null || client.player == null) return 0;
        Ledger.Status status = ledger.choose(e, choice, config.tieRefunds,
                money(config.confirmFrom, "100M"), System.currentTimeMillis());
        if (status == Ledger.Status.DONE) {
            Chat.say(Component.literal(t("รายการนี้กดไปแล้ว", "Already answered")));
        } else if (status == Ledger.Status.CONFIRM) {
            Chat.say(Component.literal(t("ยอดสูง กดปุ่มเดิมอีกครั้งใน 5 วินาทีเพื่อยืนยันโอน ", "Press again within 5s to pay ")
                    + Money.format(e.payout(choice, config.tieRefunds))));
        } else {
            BigDecimal pay = e.payout(choice, config.tieRefunds);
            if (pay.signum() > 0) client.player.connection.sendCommand("pay " + e.name + " " + Money.plain(pay));
            Chat.result(e);
        }
        return 1;
    }

    /** Returns the ledger entry when the payment can be answered with a button. */
    private static Ledger.Entry onPayment(Payment p) {
        long now = System.currentTimeMillis();
        boolean isBid = p.incoming() && auction != null && auction.bid(p.name(), p.amount(), now);
        boolean isRefund = !p.incoming() && auction != null && auction.takeRefund(p.name(), p.amount());
        // auction money is not part of the gambling profit
        if (!isBid && !isRefund) {
            config.stats.add(p);
            config.save();
        }
        if (!p.incoming()) ledger.confirm(p.name(), p.amount(), config.tieRefunds);
        Hud.payment(p, isBid);
        return p.incoming() && !isBid ? ledger.add(p.name(), p.amount()) : null;
    }

    public static void startAuction(ItemStack item, int count, int seconds, BigDecimal min, BigDecimal max) {
        auctionItem = item.copy();
        String name = item.getHoverName().getString() + (count > 1 ? " x" + count : "");
        auction = new Auction(name, seconds * 1000L, min, max, System.currentTimeMillis());
        if (config.extend) {
            auction.extendWindowMs = config.extendWindow * 1000L;
            auction.extendByMs = config.extendBy * 1000L;
        }
    }

    public static String announcement() {
        String text = "Auction: " + auction.itemName + " | min " + Money.format(auction.minBid)
                + " | " + auction.durationMs / 1000 + "s | /pay me to bid";
        return auction.buyout.signum() > 0 ? text + " | buy now " + Money.format(auction.buyout) : text;
    }
}
