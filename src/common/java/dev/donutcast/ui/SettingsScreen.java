package dev.donutcast.ui;

import dev.donutcast.Config;
import dev.donutcast.DonutCast;
import dev.donutcast.core.Payment;
import dev.donutcast.core.Stats;
import dev.donutcast.platform.BaseScreen;
import dev.donutcast.platform.Canvas;
import dev.donutcast.platform.Compat;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

import java.math.BigDecimal;
import java.util.function.Supplier;

public final class SettingsScreen extends BaseScreen {
    private static final String[] CORNERS = {"ซ้ายบน", "ขวาบน", "ซ้ายล่าง", "ขวาล่าง"};
    private int slot;

    public SettingsScreen() {
        super(Component.literal("DonutCast"));
    }

    @Override
    protected void init() {
        Config c = DonutCast.config;
        slot = 0;
        option(() -> "แจ้งเตือนกลางจอ: " + onOff(c.alerts), () -> c.alerts = !c.alerts);
        option(() -> "เสียง: " + onOff(c.sound), () -> c.sound = !c.sound);
        option(() -> "ขนาดแจ้งเตือน: x" + Overlay.ALERT_SIZES[Math.floorMod(c.alertSize, Overlay.ALERT_SIZES.length)],
                () -> c.alertSize = (c.alertSize + 1) % Overlay.ALERT_SIZES.length);
        option(() -> "ค้างบนจอ: " + c.alertSeconds + " วิ", () -> c.alertSeconds = c.alertSeconds % 10 + 1);
        option(() -> "สีชื่อ: " + color(c.nameColor), () -> c.nameColor = next(c.nameColor));
        option(() -> "สีเงินเข้า: " + color(c.inColor), () -> c.inColor = next(c.inColor));
        option(() -> "สีเงินออก: " + color(c.outColor), () -> c.outColor = next(c.outColor));
        option(() -> "กล่องสถิติ: " + onOff(c.statsHud), () -> c.statsHud = !c.statsHud);
        option(() -> "ตำแหน่งสถิติ: " + CORNERS[Math.floorMod(c.statsCorner, 4)], () -> c.statsCorner = (c.statsCorner + 1) % 4);
        option(() -> "ตำแหน่งประมูล: " + CORNERS[Math.floorMod(c.auctionCorner, 4)], () -> c.auctionCorner = (c.auctionCorner + 1) % 4);
        action("ทดสอบเงินเข้า", () -> test(true));
        action("ทดสอบเงินออก", () -> test(false));
        action("รีเซ็ตสถิติ", () -> c.stats = new Stats());
        action("ระบบประมูล >", () -> Compat.open(new AuctionScreen()));
    }

    private void test(boolean incoming) {
        DonutCast.alert(new Payment(incoming, "Steve", new BigDecimal("2500000"), BigDecimal.ZERO));
    }

    private static String onOff(boolean value) { return value ? "เปิด" : "ปิด"; }
    private static String color(int i) { return Overlay.COLOR_NAMES[Math.floorMod(i, Overlay.COLOR_NAMES.length)]; }
    private static int next(int i) { return (i + 1) % Overlay.COLORS.length; }

    private Button place(Component label, Button.OnPress press) {
        int x = width / 2 - 154 + (slot % 2) * 158;
        int y = 30 + (slot / 2) * 22;
        slot++;
        return addRenderableWidget(Button.builder(label, press).bounds(x, y, 150, 20).build());
    }

    private void option(Supplier<String> label, Runnable change) {
        place(Component.literal(label.get()), button -> {
            change.run();
            DonutCast.config.save();
            button.setMessage(Component.literal(label.get()));
        });
    }

    private void action(String label, Runnable run) {
        place(Component.literal(label), button -> {
            run.run();
            DonutCast.config.save();
        });
    }

    @Override
    protected void drawBack(Canvas c) {
        c.fill(width / 2 - 162, 8, width / 2 + 162, 30 + 7 * 22 + 6, 0xD0101418);
        Component heading = Overlay.bold("DonutCast - ตั้งค่า");
        c.text(font, heading, width / 2 - font.width(heading) / 2, 16, 0xFFFFFFFF);
    }
}
