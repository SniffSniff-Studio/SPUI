import net.minecraft.client.Minecraft;
import studio.sniffsniff.spui.SpScreen;
import studio.sniffsniff.spui.Ui;
import static studio.sniffsniff.spui.Ui.*;

public final class Example {
    public static void open() {
        Theme ocean = Theme.builder()
                .background(0xff091620).foreground(0xfff0f9ff)
                .panel(0xff162534).control(0xff253c51)
                .border(0xff436682).accent(0xff6af3c2)
                .hover(0xff365879).pressed(0xff21584f)
                .padding(6).radius(5).sliderThumb(12).build();
        Label status = new Label("Ready");
        Button apply = new Button("Apply", () -> status.value = "Applied");
        apply.style(ocean.toBuilder().control(0xff16604a).build());
        Button close = new Button("Close", () -> Minecraft.getInstance().gui.setScreen(null));
        Panel card = new Panel();
        card.spacing(12, 6).size(260, 0);
        card.add(new Badge(), new TextBox("", text -> status.value = text),
                status, row(apply, close));
        ScrollContainer page = new ScrollContainer(card);
        page.align(Align.CENTER);
        Ui ui = new Ui(page, ocean);
        Minecraft.getInstance().gui.setScreen(new SpScreen("Settings", ui));
    }

    private static final class Badge extends Node {
        @Override public void paint(Canvas canvas, Theme style) {
            canvas.text("Profile", x + style.padding(), y + 6, style.accent());
        }
    }
}
