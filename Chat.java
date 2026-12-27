package dev.donutcast;

import dev.donutcast.core.Ledger;
import dev.donutcast.core.Money;
import dev.donutcast.core.Payment;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Highlighting and the x2 / lose / tie buttons. */
public final class Chat {
    private static final int NAME = 0x38BDF8;
    private static final int IN = 0x4ADE80;
    private static final int OUT = 0xF87171;

    private Chat() {}

    static MutableComponent colored(String text, int rgb) {
        return Component.literal(text).withStyle(s -> s.withColor(rgb).withBold(true));
    }

    private static MutableComponent button(String label, int rgb, String command) {
        return Component.literal(" [" + label + "]")
                .withStyle(s -> s.withColor(rgb).withBold(true).withClickEvent(new ClickEvent.RunCommand(command)));
    }

    /** The server's message again, with the name and amount coloured. */
    static Component decorate(String text, int[] span, Payment p, Ledger.Entry entry) {
        MutableComponent result;
        if (DonutCast.config.chatHighlight) {
            boolean nameFirst = span[0] < span[2];
            int a = nameFirst ? span[0] : span[2];
            int b = nameFirst ? span[1] : span[3];
            int c = nameFirst ? span[2] : span[0];
            int d = nameFirst ? span[3] : span[1];
            int money = p.incoming() ? IN : OUT;
            result = Component.empty()
                    .append(Component.literal(text.substring(0, a)))
                    .append(colored(text.substring(a, b), nameFirst ? NAME : money))
                    .append(Component.literal(text.substring(b, c)))
                    .append(colored(text.substring(c, d), nameFirst ? money : NAME))
                    .append(Component.literal(text.substring(d)));
        } else {
            result = Component.empty().append(Component.literal(text));
        }
        if (entry != null && DonutCast.config.chatButtons) {
            result.append(button("x2", IN, "/dcpay x2 " + entry.id))
                    .append(button(DonutCast.t("แพ้", "LOSE"), OUT, "/dcpay lose " + entry.id))
                    .append(button(DonutCast.t("เสมอ", "TIE"), 0xFBBF24, "/dcpay tie " + entry.id));
        }
        return result;
    }

    static void say(Component message) {
        Minecraft client = Minecraft.getInstance();
        client.gui.hud.getChat().addClientSystemMessage(message);
    }

    /** A highlighted line that stays in chat after a button was used. */
    static void result(Ledger.Entry e) {
        String label = switch (e.choice) {
            case DOUBLE -> "x2";
            case TIE -> DonutCast.t("เสมอ", "TIE");
            default -> DonutCast.t("แพ้", "LOSE");
        };
        int rgb = switch (e.choice) {
            case DOUBLE -> IN;
            case TIE -> 0xFBBF24;
            default -> OUT;
        };
        java.math.BigDecimal pay = e.payout(e.choice, DonutCast.config.tieRefunds);
        MutableComponent line = colored("✔ [" + label + "] ", rgb)
                .append(colored(e.name, NAME))
                .append(Component.literal(" " + DonutCast.t("เดิมพัน", "bet") + " "))
                .append(colored(Money.format(e.amount), IN));
        if (pay.signum() > 0) {
            line.append(Component.literal(" " + DonutCast.t("โอนคืน", "pay") + " "))
                    .append(colored(Money.format(pay), OUT));
        }
        say(line);
    }
}
