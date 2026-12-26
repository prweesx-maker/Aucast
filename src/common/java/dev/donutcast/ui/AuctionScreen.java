package dev.donutcast.ui;

import dev.donutcast.Config;
import dev.donutcast.DonutCast;
import dev.donutcast.core.Money;
import dev.donutcast.platform.BaseScreen;
import dev.donutcast.platform.Canvas;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public final class AuctionScreen extends BaseScreen {
    private static final int MIN_SECONDS = 10;
    private static final int MAX_SECONDS = 3600;

    private record Slot(ItemStack stack, int x, int y) {}

    private final List<Slot> slots = new ArrayList<>();
    private ItemStack selected = ItemStack.EMPTY;
    private EditBox seconds;
    private String message = "";
    private int refundIndex;

    public AuctionScreen() {
        super(Component.literal("Auction"));
    }

    @Override
    protected void init() {
        Config cfg = DonutCast.config;
        slots.clear();
        int left = width / 2 - 90;

        if (selected.isEmpty() && minecraft.player != null) selected = minecraft.player.getMainHandItem().copy();

        button("ใช้ของในมือ", left, 30, 180, () -> {
            if (minecraft.player != null) selected = minecraft.player.getMainHandItem().copy();
        });

        if (minecraft.player != null) {
            // 36 inventory slots, hotbar first
            for (int i = 0; i < 36; i++) {
                ItemStack stack = minecraft.player.getInventory().getItem(i);
                int x = left + (i % 9) * 20;
                int y = 53 + (i / 9) * 20;
                if (stack.isEmpty()) continue;
                slots.add(new Slot(stack, x, y));
                addRenderableWidget(Button.builder(Component.empty(), b -> selected = stack.copy())
                        .bounds(x, y, 20, 20).build());
            }
        }

        button("-10", left, 146, 28, () -> adjust(-10));
        seconds = box(left + 30, 146, 40, String.valueOf(cfg.auctionSeconds), v -> {
            if (v.matches("\\d{1,4}")) cfg.auctionSeconds = Integer.parseInt(v);
        });
        button("+10", left + 72, 146, 28, () -> adjust(10));
        box(left + 104, 146, 36, cfg.minBid, v -> cfg.minBid = v);
        box(left + 144, 146, 36, cfg.maxBid, v -> cfg.maxBid = v);

        button("เริ่มประมูล", left, 170, 88, this::start);
        button("จบประมูลทันที", left + 92, 170, 88, () -> {
            if (DonutCast.auction != null) DonutCast.auction.finish(System.currentTimeMillis());
        });
        button("คัดลอกข้อความประกาศ", left, 192, 180, () -> {
            if (DonutCast.auction == null) {
                message = "ยังไม่ได้เริ่มประมูล";
                return;
            }
            minecraft.keyboardHandler.setClipboard(DonutCast.announcement());
            message = "คัดลอกแล้ว กด Ctrl+V ในแชท";
        });
        button("คัดลอกคำสั่งคืนเงิน (ทีละคน)", left, 214, 180, this::copyRefund);
    }

    private void adjust(int delta) {
        Config cfg = DonutCast.config;
        cfg.auctionSeconds = Math.max(MIN_SECONDS, Math.min(MAX_SECONDS, cfg.auctionSeconds + delta));
        seconds.setValue(String.valueOf(cfg.auctionSeconds));
    }

    private void start() {
        Config cfg = DonutCast.config;
        BigDecimal min = Money.parse(cfg.minBid);
        BigDecimal max = Money.parse(cfg.maxBid);
        if (DonutCast.auction != null && !DonutCast.auction.finished()) message = "มีประมูลอยู่แล้ว";
        else if (selected.isEmpty()) message = "เลือกของก่อน";
        else if (min == null || max == null) message = "ราคาไม่ถูกต้อง (เช่น 500K, 2M)";
        else if (max.signum() > 0 && max.compareTo(min) < 0) message = "ราคาสูงสุดต้องไม่ต่ำกว่าขั้นต่ำ";
        else {
            cfg.auctionSeconds = Math.max(MIN_SECONDS, Math.min(MAX_SECONDS, cfg.auctionSeconds));
            cfg.save();
            DonutCast.startAuction(selected, cfg.auctionSeconds, min, max);
            refundIndex = 0;
            onClose();
        }
    }

    private void copyRefund() {
        if (DonutCast.auction == null || !DonutCast.auction.finished()) {
            message = "ใช้ได้หลังประมูลจบ";
            return;
        }
        List<Map.Entry<String, BigDecimal>> refunds = new ArrayList<>(DonutCast.auction.refunds().entrySet());
        if (refundIndex >= refunds.size()) {
            message = refunds.isEmpty() ? "ไม่มีใครต้องคืนเงิน" : "คัดลอกครบทุกคนแล้ว";
            return;
        }
        Map.Entry<String, BigDecimal> r = refunds.get(refundIndex++);
        minecraft.keyboardHandler.setClipboard("/pay " + r.getKey() + " " + Money.plain(r.getValue()));
        message = refundIndex + "/" + refunds.size() + " " + r.getKey() + " " + Money.format(r.getValue());
    }

    private void button(String label, int x, int y, int w, Runnable run) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> run.run()).bounds(x, y, w, 20).build());
    }

    private EditBox box(int x, int y, int w, String value, Consumer<String> onChange) {
        EditBox box = new EditBox(font, x, y, w, 20, Component.empty());
        box.setMaxLength(12);
        box.setValue(value);
        box.setResponder(onChange);
        return addRenderableWidget(box);
    }

    @Override
    public void onClose() {
        DonutCast.config.save();
        super.onClose();
    }

    @Override
    protected void drawBack(Canvas c) {
        int left = width / 2 - 90;
        c.fill(left - 8, 2, left + 188, 248, 0xE0141A1B);
        Component heading = Overlay.bold("ประมูล");
        c.text(font, heading, left, 8, 0xFFFFFFFF);
        String item = selected.isEmpty() ? "-" : selected.getHoverName().getString() + " x" + selected.getCount();
        c.text(font, Overlay.bold("เลือก: " + item), left, 19, 0xFFFBBF24);
        c.text(font, Component.literal("เวลา (วิ)"), left + 30, 135, 0xFF9CA3AF);
        c.text(font, Component.literal("ขั้นต่ำ"), left + 104, 135, 0xFF9CA3AF);
        c.text(font, Component.literal("สูงสุด"), left + 144, 135, 0xFF9CA3AF);
        c.text(font, Component.literal(message), left, 237, 0xFFFCA5A5);
    }

    @Override
    protected void drawFront(Canvas c) {
        for (Slot s : slots) c.item(s.stack(), s.x() + 2, s.y() + 2);
    }
}
