package dev.donutcast.ui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.donutcast.Config;
import dev.donutcast.DonutCast;
import dev.donutcast.core.Ledger;
import dev.donutcast.core.Money;
import dev.donutcast.core.Stats;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

public final class MenuScreen extends UiScreen {
    public enum Page { HOME, AUCTION, PICKER, DONATE, BETS, STATS, SETTINGS }

    private static ItemStack selected = ItemStack.EMPTY;
    private static int count = 1;

    private Page current;
    private int tab;
    private boolean inventoryOnly;
    private String search = "";
    private String message = "";
    private int refundIndex;
    private KeyMapping binding;
    private List<ItemStack> allItems;

    public MenuScreen(Page page) {
        this.current = page;
    }

    private static String t(String th, String en) { return DonutCast.t(th, en); }

    private void go(Page page) {
        current = page;
        message = "";
        binding = null;
        transition();
    }

    // ---------------------------------------------------------------- frame

    @Override
    protected void window() {
        Config c = DonutCast.config;
        d.round(10, 8, 82, 18, 7, c.color1, c.color2, 1f);
        d.center("DonutCast", 51, 13, 0xFFFFFF, true, 1f, true);
        String server = minecraft.getCurrentServer() == null ? "Singleplayer" : minecraft.getCurrentServer().ip;
        d.text("● " + d.trim(server, 120, false), 100, 13, MUTED);
        if (current != Page.HOME) {
            button(t("< กลับ", "< Back"), 368, 8, 62, 18, false,
                    () -> go(current == Page.PICKER ? Page.AUCTION : Page.HOME));
        }
        d.text("DonutCast 2.0  |  26.3", 12, H - 13, MUTED);
    }

    @Override
    protected void page() {
        switch (current) {
            case HOME -> home();
            case AUCTION -> auction();
            case PICKER -> picker();
            case DONATE -> donate();
            case BETS -> bets();
            case STATS -> stats();
            case SETTINGS -> settings();
        }
    }

    private void home() {
        String[][] cards = {
            {t("ประมูล", "Auction"), t("เปิดประมูลของ รับราคาผ่าน /pay", "Sell items, bids via /pay")},
            {t("โดเนท", "Donations"), t("การ์ดและอนิเมชันตอนมีคนโอน", "Cards and animations")},
            {t("เดิมพัน", "Bets"), t("กดจ่าย x2 / แพ้ / เสมอ", "Pay x2 / lose / tie")},
            {t("สถิติเงิน", "Money stats"), t("Win streak และกำไร", "Win streak and profit")},
            {t("ตั้งค่า", "Settings"), t("สี ขนาด เสียง ปุ่มลัด", "Look, sound and keys")},
        };
        ItemStack[] icons = {new ItemStack(Items.GOLD_INGOT), new ItemStack(Items.EMERALD), new ItemStack(Items.TOTEM_OF_UNDYING),
            new ItemStack(Items.DIAMOND), new ItemStack(Items.COMPARATOR)};
        Page[] pages = {Page.AUCTION, Page.DONATE, Page.BETS, Page.STATS, Page.SETTINGS};
        for (int i = 0; i < cards.length; i++) {
            int x = 12 + (i % 3) * 140;
            int y = 38 + (i / 3) * 102;
            float hover = ease("card" + i, over(x, y, 134, 94) ? 1 : 0);
            int lift = Math.round(3 * hover);
            Page target = pages[i];
            d.round(x - 1, y - lift - 1, 136, 96, 10, DonutCast.config.color1, DonutCast.config.color2, 0.35f + 0.65f * hover);
            d.round(x, y - lift, 134, 94, 9, 0xFFFFFF, 1f);
            d.round(x + 8, y - lift + 8, 26, 26, 7, 0xDCEBFF, 1f);
            d.item(icons[i], x + 13, y - lift + 13, 16);
            d.text(cards[i][0], x + 40, y - lift + 16, INK, true, 1f, false);
            d.text(d.trim(cards[i][1], 144, false), x + 8, y - lift + 42, MUTED, false, 0.85f, false);
            button(t("เปิด", "Open"), x + 8, y - lift + 66, 118, 20, true, () -> go(target));
            hit(x, y, 134, 94, () -> go(target));
        }
    }

    // ---------------------------------------------------------------- auction

    private void auction() {
        Config c = DonutCast.config;
        d.round(12, 34, 138, 214, 10, 0xFFFFFF, 1f);
        d.round(33, 44, 96, 96, 10, 0xDCEBFF, 1f);
        if (selected.isEmpty()) {
            d.center("+", 81, 76, c.color2, true, 4f, false);
        } else {
            float bob = (float) Math.sin(System.currentTimeMillis() / 500.0) * 2;
            d.item(selected, 49, 60 + bob, 64);
        }
        d.center(selected.isEmpty() ? t("จะขายอะไร?", "What are you selling?")
                : d.trim(selected.getHoverName().getString(), 128, true), 81, 148, INK, true, 1f, false);
        d.text(t("จำนวน", "Amount"), 28, 170, MUTED);
        field("count", 78, 164, 56, 18, () -> String.valueOf(count), s -> {
            if (s.matches("\\d{1,4}")) count = Math.max(1, Integer.parseInt(s));
        });
        button(t("เลือกไอเทม", "Pick item"), 22, 192, 118, 22, true, () -> go(Page.PICKER));
        button(t("ใช้ของในมือ", "Item in hand"), 22, 220, 118, 20, false, () -> {
            if (minecraft.player == null) return;
            selected = minecraft.player.getMainHandItem().copy();
            count = Math.max(1, selected.getCount());
        });

        d.text(t("นานแค่ไหน? (วินาที 10-3600)", "How long? (seconds, 10-3600)"), 160, 38, MUTED);
        int[] choices = {30, 60, 300, 600, 1800};
        String[] labels = {"30s", "1m", "5m", "10m", "30m"};
        for (int i = 0; i < choices.length; i++) {
            int seconds = choices[i];
            button(labels[i], 160 + i * 38, 50, 35, 18, c.auctionSeconds == seconds, () -> c.auctionSeconds = seconds);
        }
        field("seconds", 353, 50, 76, 18, () -> String.valueOf(c.auctionSeconds), s -> {
            if (s.matches("\\d{1,4}")) c.auctionSeconds = Integer.parseInt(s);
        });
        d.text(t("ราคาเริ่มต้น", "Starting bid"), 160, 82, INK);
        field("min", 300, 76, 129, 18, () -> c.minBid, s -> c.minBid = s);
        d.text(t("ราคาสูงสุด (0 = ไม่จำกัด)", "Buy now (0 = none)"), 160, 104, INK);
        field("max", 300, 98, 129, 18, () -> c.maxBid, s -> c.maxBid = s);

        d.round(156, 122, 276, 58, 8, 0xFFFFFF, 1f);
        toggle(t("ต่อเวลาเมื่อมีคนเสนอท้ายเกม", "Extend on late bids"), 164, 127, 260, c.extend, () -> c.extend = !c.extend);
        d.text(t("ถ้าเสนอใน (วิ) สุดท้าย", "Bid in the last (s)"), 168, 148, MUTED);
        field("window", 374, 144, 50, 14, () -> String.valueOf(c.extendWindow), s -> {
            if (s.matches("\\d{1,3}")) c.extendWindow = Integer.parseInt(s);
        });
        d.text(t("ต่อเพิ่ม (วิ)", "Extend by (s)"), 168, 166, MUTED);
        field("by", 374, 162, 50, 14, () -> String.valueOf(c.extendBy), s -> {
            if (s.matches("\\d{1,3}")) c.extendBy = Integer.parseInt(s);
        });

        boolean running = DonutCast.auction != null && !DonutCast.auction.finished();
        String start = running ? t("จบประมูลเดี๋ยวนี้", "End now")
                : selected.isEmpty() ? t("เลือกไอเทมก่อน", "Pick an item first") : t("เริ่มประมูล", "Start auction");
        button(start, 156, 186, 276, 24, true, this::startOrEnd);
        button(t("คัดลอกประกาศ", "Copy announcement"), 156, 214, 135, 18, false, this::copyAnnouncement);
        button(t("คัดลอกคืนเงิน", "Copy next refund"), 297, 214, 135, 18, false, this::copyRefund);
        d.text(message.isEmpty() ? t("ราคานับเมื่อโอนผ่าน /pay แล้วเท่านั้น", "A bid counts once paid via /pay") : message,
                160, 238, message.isEmpty() ? MUTED : 0xDC2626);
    }

    private void startOrEnd() {
        Config c = DonutCast.config;
        if (DonutCast.auction != null && !DonutCast.auction.finished()) {
            DonutCast.auction.finish(System.currentTimeMillis());
            return;
        }
        BigDecimal min = Money.parse(c.minBid);
        BigDecimal max = Money.parse(c.maxBid);
        if (selected.isEmpty()) message = t("เลือกไอเทมก่อน", "Pick an item first");
        else if (min == null || max == null) message = t("ราคาไม่ถูกต้อง เช่น 500K, 2M", "Bad price, e.g. 500K, 2M");
        else if (max.signum() > 0 && max.compareTo(min) < 0) message = t("ราคาสูงสุดต้องไม่ต่ำกว่าราคาเริ่ม", "Buy now is below the start");
        else {
            c.auctionSeconds = Math.max(10, Math.min(3600, c.auctionSeconds));
            DonutCast.startAuction(selected, count, c.auctionSeconds, min, max);
            refundIndex = 0;
            onClose();
        }
    }

    private void copyAnnouncement() {
        if (DonutCast.auction == null) {
            message = t("ยังไม่ได้เริ่มประมูล", "No auction yet");
            return;
        }
        minecraft.keyboardHandler.setClipboard(DonutCast.announcement());
        message = t("คัดลอกแล้ว กด Ctrl+V ในแชท", "Copied, paste it in chat");
    }

    private void copyRefund() {
        if (DonutCast.auction == null || !DonutCast.auction.finished()) {
            message = t("ใช้ได้หลังประมูลจบ", "Available after the auction");
            return;
        }
        List<Map.Entry<String, BigDecimal>> refunds = new ArrayList<>(DonutCast.auction.refunds().entrySet());
        if (refundIndex >= refunds.size()) {
            message = refunds.isEmpty() ? t("ไม่มีใครต้องคืนเงิน", "Nobody to refund") : t("คัดลอกครบแล้ว", "All copied");
            return;
        }
        Map.Entry<String, BigDecimal> r = refunds.get(refundIndex++);
        minecraft.keyboardHandler.setClipboard("/pay " + r.getKey() + " " + Money.plain(r.getValue()));
        message = refundIndex + "/" + refunds.size() + " " + r.getKey() + " " + Money.format(r.getValue());
    }

    private void picker() {
        if (allItems == null) {
            allItems = new ArrayList<>();
            for (var item : BuiltInRegistries.ITEM) {
                if (item != Items.AIR) allItems.add(new ItemStack(item));
            }
        }
        field("search", 12, 34, 220, 18, () -> search, s -> {
            search = s;
            scroll = 0;
        });
        if (search.isEmpty()) d.text(t("พิมพ์ค้นหา...", "Type to search..."), 100, 39, MUTED);
        button(t("ทุกไอเทม", "All items"), 240, 34, 92, 18, !inventoryOnly, () -> { inventoryOnly = false; scroll = 0; });
        button(t("ในกระเป๋า", "Inventory"), 338, 34, 90, 18, inventoryOnly, () -> { inventoryOnly = true; scroll = 0; });

        List<ItemStack> source = allItems;
        if (inventoryOnly) {
            source = new ArrayList<>();
            for (int i = 0; minecraft.player != null && i < 36; i++) {
                ItemStack s = minecraft.player.getInventory().getItem(i);
                if (!s.isEmpty()) source.add(s);
            }
        }
        String q = search.toLowerCase();
        List<ItemStack> found = new ArrayList<>();
        for (ItemStack s : source) {
            if (q.isEmpty() || s.getHoverName().getString().toLowerCase().contains(q)
                    || BuiltInRegistries.ITEM.getKey(s.getItem()).toString().contains(q)) found.add(s);
        }
        int columns = 18;
        int rows = 8;
        int pages = Math.max(0, (found.size() + columns - 1) / columns - rows);
        scroll = Math.min(scroll, pages);
        ItemStack hovered = null;
        for (int i = 0; i < columns * rows; i++) {
            int index = scroll * columns + i;
            if (index >= found.size()) break;
            ItemStack s = found.get(index);
            int x = 13 + (i % columns) * 23;
            int y = 60 + (i / columns) * 22;
            boolean on = over(x, y, 22, 21);
            if (on) hovered = s;
            d.round(x, y, 22, 21, 5, on ? DonutCast.config.color1 : 0xFFFFFF, 1f);
            d.item(s, x + 3, y + 2.5f, 16);
            hit(x, y, 22, 21, () -> {
                selected = s.copy();
                count = Math.max(1, s.getCount());
                go(Page.AUCTION);
            });
        }
        d.text(hovered != null ? hovered.getHoverName().getString()
                : found.size() + " " + t("รายการ  (เลื่อนลูกกลิ้งเมาส์)", "items (use the scroll wheel)"), 14, 238, INK);
        if (pages > 0) {
            button("▲", 376, 236, 24, 14, false, () -> scroll = Math.max(0, scroll - rows));
            button("▼", 404, 236, 24, 14, false, () -> scroll += rows);
        }
    }

    // ---------------------------------------------------------------- donate, bets, stats

    private void donate() {
        Config c = DonutCast.config;
        d.round(12, 34, 206, 214, 10, 0xFFFFFF, 1f);
        toggle(t("แสดงการ์ดโดเนท", "Donation cards"), 22, 42, 186, c.alerts, () -> c.alerts = !c.alerts);
        toggle(t("แจ้งเตือนเงินออกด้วย", "Cards for money out"), 22, 62, 186, c.outAlerts, () -> c.outAlerts = !c.outAlerts);
        toggle("Achievement: Rich Friend", 22, 82, 186, c.achievement, () -> c.achievement = !c.achievement);
        toggle(t("เขย่าจอระดับ MYTHIC", "Shake on MYTHIC"), 22, 102, 186, c.shake, () -> c.shake = !c.shake);
        d.text("BIG SPENDER " + t("ตั้งแต่", "from"), 22, 130, INK);
        field("big", 140, 126, 68, 16, () -> c.bigFrom, s -> c.bigFrom = s);
        d.text("LEGENDARY " + t("ตั้งแต่", "from"), 22, 152, INK);
        field("legend", 140, 148, 68, 16, () -> c.legendaryFrom, s -> c.legendaryFrom = s);
        d.text("MYTHIC " + t("ตั้งแต่", "from"), 22, 174, INK);
        field("mythic", 140, 170, 68, 16, () -> c.mythicFrom, s -> c.mythicFrom = s);
        d.text(t("การ์ดค้าง (วิ) ", "Card seconds ") + c.cardSeconds, 22, 196, INK);
        slider(22, 208, 186, (c.cardSeconds - 2) / 13f, f -> c.cardSeconds = 2 + Math.round(f * 13), 0xC7DBF5, c.color2);

        d.text(t("ทดสอบ (ปิดเมนูแล้วดูบนจอ)", "Test (closes the menu)"), 232, 38, MUTED);
        String[] amounts = {"10M", "600M", "1B", "5B"};
        String[] labels = {t("การ์ด $10M", "Card $10M"), "BIG SPENDER $600M", "LEGENDARY $1B", "MYTHIC $5B"};
        for (int i = 0; i < amounts.length; i++) {
            BigDecimal amount = Money.parse(amounts[i]);
            button(labels[i], 232, 52 + i * 30, 196, 24, true, () -> {
                String name = minecraft.player == null ? "Steve" : minecraft.player.getName().getString();
                onClose();
                Hud.test(name, amount);
            });
        }
    }

    private void bets() {
        Config c = DonutCast.config;
        toggle(t("ไฮไลต์ชื่อ/เงินในแชท", "Highlight in chat"), 14, 34, 190, c.chatHighlight, () -> c.chatHighlight = !c.chatHighlight);
        toggle(t("ปุ่มในแชท", "Buttons in chat"), 232, 34, 196, c.chatButtons, () -> c.chatButtons = !c.chatButtons);
        toggle(t("เสมอ = คืนเงิน", "Tie refunds the bet"), 14, 52, 190, c.tieRefunds, () -> c.tieRefunds = !c.tieRefunds);
        d.text(t("ยืนยันซ้ำเมื่อโอนตั้งแต่", "Confirm payouts from"), 232, 55, INK);
        field("confirm", 372, 52, 56, 14, () -> c.confirmFrom, s -> c.confirmFrom = s);

        List<Ledger.Entry> entries = DonutCast.ledger.entries;
        if (entries.isEmpty()) d.center(t("ยังไม่มีรายการเงินเข้า", "No payments yet"), W / 2f, 140, MUTED, false, 1f, false);
        int rows = 7;
        scroll = Math.min(scroll, Math.max(0, entries.size() - rows));
        for (int i = 0; i < rows && scroll + i < entries.size(); i++) {
            Ledger.Entry e = entries.get(scroll + i);
            int y = 74 + i * 25;
            int mark = e.choice == Ledger.Choice.DOUBLE ? 0x22C55E : e.choice == Ledger.Choice.LOSE ? 0xEF4444
                    : e.choice == Ledger.Choice.TIE ? 0xF59E0B : 0xFFFFFF;
            d.round(12, y, 420, 23, 6, Draw.mix(0xFFFFFF, mark, 0.25f), 1f);
            d.face(e.name, 18, y + 4, 15);
            int nameWidth = d.width(e.name, true);
            d.round(38, y + 5, nameWidth + 8, 13, 4, 0x0EA5E9, 1f);
            d.text(e.name, 42, y + 8, 0xFFFFFF, true, 1f, false);
            String sum = Money.format(e.amount);
            d.round(52 + nameWidth, y + 5, d.width(sum, true) + 8, 13, 4, 0x16A34A, 1f);
            d.text(sum, 56 + nameWidth, y + 8, 0xFFFFFF, true, 1f, false);
            choiceButton(e, Ledger.Choice.DOUBLE, "x2", 282, y, 0x22C55E);
            choiceButton(e, Ledger.Choice.LOSE, t("แพ้", "Lose"), 332, y, 0xEF4444);
            choiceButton(e, Ledger.Choice.TIE, t("เสมอ", "Tie"), 382, y, 0xF59E0B);
        }
    }

    private void choiceButton(Ledger.Entry e, Ledger.Choice choice, String label, int x, int y, int rgb) {
        boolean chosen = e.choice == choice;
        boolean open = e.choice == Ledger.Choice.NONE;
        float hover = ease("c" + e.id + choice, open && over(x, y + 3, 46, 17) ? 1 : 0);
        d.round(x, y + 3, 46, 17, 6, chosen ? rgb : Draw.mix(0xDCEBFF, rgb, hover * 0.5f), open || chosen ? 1f : 0.4f);
        d.center((chosen ? (e.confirmed ? "✔✔ " : "✔ ") : "") + label, x + 23, y + 8, chosen ? 0xFFFFFF : INK, chosen, 1f, false);
        if (open) hit(x, y + 3, 46, 17, () -> DonutCast.choose(e.id, choice));
    }

    private void stats() {
        Stats s = DonutCast.config.stats;
        String[] labels = {"Win streak", t("เงินเข้า", "Received"), t("เงินออก", "Paid"), t("กำไร", "Profit")};
        String[] values = {String.valueOf(s.streak), Money.format(s.received), Money.format(s.paid), Money.format(s.profit())};
        int[] colors = {0x16A34A, 0x16A34A, 0xDC2626, s.profit().signum() < 0 ? 0xDC2626 : 0x16A34A};
        for (int i = 0; i < 4; i++) {
            int x = 12 + (i % 2) * 213;
            int y = 38 + (i / 2) * 78;
            d.round(x, y, 207, 70, 10, 0xFFFFFF, 1f);
            d.text(labels[i], x + 12, y + 10, MUTED);
            d.text(values[i], x + 12, y + 30, colors[i], true, 2.5f, false);
        }
        button(t("รีเซ็ตสถิติ", "Reset stats"), 160, 206, 120, 22, false, () -> DonutCast.config.stats = new Stats());
    }

    // ---------------------------------------------------------------- settings

    private void settings() {
        Config c = DonutCast.config;
        String[] tabs = {"General", "GUI", "Overlay", "Keys"};
        for (int i = 0; i < tabs.length; i++) {
            int index = i;
            button(tabs[i], 12 + i * 106, 32, 102, 18, tab == i, () -> { tab = index; transition(); });
        }
        d.round(40, 56, 360, 190, 10, 0xFFFFFF, 1f);
        if (tab == 0) general(c);
        else if (tab == 1) gui(c);
        else if (tab == 2) overlay(c);
        else keys();
    }

    private void general(Config c) {
        toggle(t("เสียงคลิก", "Click sound"), 54, 66, 332, c.clickSound, () -> c.clickSound = !c.clickSound);
        toggle(t("เสียงโดเนท", "Donation sounds"), 54, 88, 332, c.sound, () -> c.sound = !c.sound);
        d.text(t("ความดัง ", "Volume ") + c.volume + "%", 54, 114, INK);
        slider(220, 110, 166, c.volume / 100f, f -> c.volume = Math.round(f * 100), 0xC7DBF5, c.color2);
        d.text(t("ภาษา", "Language"), 54, 140, INK);
        button(c.thai ? "ไทย" : "English", 286, 134, 100, 20, false, () -> c.thai = !c.thai);
    }

    private void gui(Config c) {
        d.text(t("ขนาดเมนู ", "Menu size ") + c.menuSize + "%", 54, 68, INK);
        // applied on click only, so the slider does not move under the mouse
        int[] sizes = {80, 90, 100, 112};
        for (int i = 0; i < sizes.length; i++) {
            int size = sizes[i];
            button(size + "%", 202 + i * 47, 63, 43, 18, c.menuSize == size, () -> c.menuSize = size);
        }
        toggle(t("เบลอหลังเมนู", "Blur behind menu"), 54, 88, 332, c.blur, () -> c.blur = !c.blur);
        toggle(t("หิมะ", "Snow"), 54, 108, 332, c.snow, () -> c.snow = !c.snow);
        String[] names = {t("ฟ้าขาว", "Sky"), t("น้ำเงินม่วง", "Violet"), t("มิ้นต์", "Mint"), t("ชมพู", "Pink"), t("ทอง", "Gold")};
        int[][] presets = {{0x7DD3FC, 0x3B82F6}, {0x60A5FA, 0x8B5CF6}, {0x5EEAD4, 0x10B981}, {0xF9A8D4, 0xEC4899}, {0xFCD34D, 0xF59E0B}};
        for (int i = 0; i < presets.length; i++) {
            int[] p = presets[i];
            int x = 54 + i * 67;
            d.round(x, 130, 63, 20, 6, p[0], p[1], 1f);
            d.center(names[i], x + 31.5f, 136, 0xFFFFFF, true, 0.9f, true);
            hit(x, 130, 63, 20, () -> { c.color1 = p[0]; c.color2 = p[1]; });
        }
        colorRow(t("สีที่ 1", "Colour 1"), 160, c.color1, v -> c.color1 = v);
        colorRow(t("สีที่ 2", "Colour 2"), 196, c.color2, v -> c.color2 = v);
    }

    private void colorRow(String label, int y, int rgb, IntConsumer set) {
        float[] hsb = java.awt.Color.RGBtoHSB(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, null);
        d.text(label, 54, y + 3, INK);
        d.round(112, y, 14, 14, 4, rgb, 1f);
        // hue bar in pieces
        for (int i = 0; i < 24; i++) d.fill(134 + i * 10.5f, y + 4, 11, 6, java.awt.Color.HSBtoRGB(i / 23f, 0.65f, 1f), 1f);
        slider(134, y, 252, hsb[0], f -> set.accept(java.awt.Color.HSBtoRGB(f, Math.max(0.3f, hsb[1]), hsb[2]) & 0xFFFFFF), -1, -1);
        slider(134, y + 16, 252, hsb[1], f -> set.accept(java.awt.Color.HSBtoRGB(hsb[0], f, hsb[2]) & 0xFFFFFF), 0xFFFFFF, rgb);
    }

    private void overlay(Config c) {
        String[] places = {t("ซ้ายบน", "Top left"), t("กลางบน", "Top centre"), t("ขวาบน", "Top right"),
            t("ซ้ายล่าง", "Bottom left"), t("ขวาล่าง", "Bottom right")};
        toggle(t("กล่อง Win Streak", "Win streak box"), 54, 64, 332, c.statsHud, () -> c.statsHud = !c.statsHud);
        d.text(t("ตำแหน่งสถิติ", "Stats position"), 54, 90, INK);
        button(places[Math.floorMod(c.statsPos, 5)], 286, 84, 100, 18, false, () -> c.statsPos = (c.statsPos + 1) % 5);
        size(t("ขนาดสถิติ", "Stats size"), 108, c.statsSize, v -> c.statsSize = v);
        d.text(t("ตำแหน่งประมูล", "Auction position"), 54, 138, INK);
        button(places[Math.floorMod(c.auctionPos, 5)], 286, 132, 100, 18, false, () -> c.auctionPos = (c.auctionPos + 1) % 5);
        size(t("ขนาดประมูล", "Auction size"), 156, c.auctionSize, v -> c.auctionSize = v);
        size(t("ขนาดการ์ดโดเนท", "Card size"), 182, c.cardSize, v -> c.cardSize = v);
    }

    private void size(String label, int y, int value, IntConsumer set) {
        d.text(label + " " + value + "%", 54, y + 3, INK);
        slider(220, y, 166, (value - 50) / 100f, f -> set.accept(50 + Math.round(f * 100)), 0xC7DBF5, DonutCast.config.color2);
    }

    private void keys() {
        keyRow(t("ปุ่มเปิดเมนู", "Open menu"), DonutCast.menuKey, 70);
        keyRow(t("ปุ่มเปิดประมูล", "Open auction"), DonutCast.auctionKey, 96);
        d.text(t("กดที่ปุ่ม แล้วกดคีย์ใหม่ (Esc = ยกเลิกปุ่ม)", "Click, then press a key (Esc unbinds)"), 54, 130, MUTED);
    }

    private void keyRow(String label, KeyMapping key, int y) {
        d.text(label, 54, y + 6, INK);
        String name = binding == key ? "> ? <" : key.getTranslatedKeyMessage().getString();
        button(name, 286, y, 100, 20, binding == key, () -> binding = key);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (binding == null) return super.keyPressed(event);
        InputConstants.Key key = InputConstants.getKey(event);
        binding.setKey(key.getValue() == InputConstants.KEY_ESCAPE ? InputConstants.UNKNOWN : key);
        binding = null;
        KeyMapping.resetMapping();
        minecraft.options.save();
        return true;
    }
}
