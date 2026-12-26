package dev.donutcast;

import dev.donutcast.core.Auction;
import dev.donutcast.core.Money;
import dev.donutcast.core.Payment;
import dev.donutcast.core.PaymentParser;
import dev.donutcast.platform.Compat;
import dev.donutcast.ui.AuctionScreen;
import dev.donutcast.ui.Overlay;
import dev.donutcast.ui.SettingsScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

import java.math.BigDecimal;

public final class DonutCast implements ClientModInitializer {
    public static final String ID = "donutcast";

    public static Config config;
    public static PaymentParser parser;
    public static Auction auction;
    public static ItemStack auctionItem = ItemStack.EMPTY;

    @Override
    public void onInitializeClient() {
        config = Config.load();
        parser = new PaymentParser(config.incomingPatterns, config.outgoingPatterns);

        KeyMapping settingsKey = Compat.key("key.donutcast.settings", 'J');
        KeyMapping auctionKey = Compat.key("key.donutcast.auction", 'K');

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay) return;
            Payment payment = parser.parse(message.getString());
            if (payment != null) onPayment(payment);
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (auction != null) auction.tick(System.currentTimeMillis());
            while (settingsKey.consumeClick()) Compat.open(new SettingsScreen());
            while (auctionKey.consumeClick()) Compat.open(new AuctionScreen());
        });

        Compat.hud(Overlay::draw);
    }

    private static void onPayment(Payment p) {
        boolean isBid = p.incoming() && auction != null
                && auction.bid(p.name(), p.amount(), System.currentTimeMillis());
        // auction money is not part of the gambling profit
        boolean isRefund = !p.incoming() && auction != null && auction.takeRefund(p.name(), p.amount());
        if (!isBid && !isRefund) {
            config.stats.add(p);
            config.save();
        }
        alert(p);
    }

    public static void alert(Payment p) {
        if (config.alerts) Overlay.push(p);
        Minecraft client = Minecraft.getInstance();
        if (config.sound && client.player != null) {
            client.player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0f, p.incoming() ? 1.2f : 0.7f);
        }
    }

    public static void startAuction(ItemStack item, int seconds, BigDecimal min, BigDecimal max) {
        auctionItem = item.copy();
        String name = item.getCount() > 1
                ? item.getHoverName().getString() + " x" + item.getCount()
                : item.getHoverName().getString();
        auction = new Auction(name, seconds * 1000L, min, max, System.currentTimeMillis());
    }

    public static String announcement() {
        String text = "Auction: " + auction.itemName + " | min " + Money.format(auction.minBid)
                + " | " + auction.durationMs / 1000 + "s | /pay me to bid";
        return auction.buyout.signum() > 0 ? text + " | buy now " + Money.format(auction.buyout) : text;
    }
}
