package studio.sniffsniff.spui;


import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.gui.screens.TitleScreen;

import static studio.sniffsniff.spui.Ui.*;

public final class Demo implements ClientModInitializer {
    @Override public void onInitializeClient() {
        if(FabricLoader.getInstance().isDevelopmentEnvironment() && Boolean.getBoolean("spui.demo"))
            Preview.install();
    }
    private static class Preview {
        static boolean shown;
        static int frames;
        static void install() {
            ClientTickEvents.END_CLIENT_TICK.register(client -> {
                boolean smoke = Boolean.getBoolean("spui.smoke");
                boolean ready = client.gui.screen() instanceof TitleScreen ||
                        (smoke && client.gui.screen() instanceof net.minecraft.client.gui.screens.AccessibilityOnboardingScreen);
                if(!shown && ready && client.gui.overlay()==null) {
                    shown=true;
                    client.gui.setScreen(screen());
                }
                if(smoke && client.gui.screen() instanceof SpScreen && ++frames==30) {
                    DemoChecks.verify();
                    System.out.println("SPUI client smoke checks passed");
                    client.stop();
                }
            });
        }
    }
    private static final Theme OCEAN = Theme.builder()
            .background(0xff091822).panel(0xff112e42).border(0xff386079)
            .hover(0xff315772).pressed(0xff187568).accent(0xff68ead2)
            .padding(6).radius(6).sliderThumb(12).build();

    public static SpScreen screen() {
        ScrollContainer page = new ScrollContainer();
        page.spacing(12, 6).align(Align.CENTER);
        Ui ui = new Ui(page, OCEAN);
        Label status = new Label("Ready");
        Panel card = new Panel();
        card.spacing(12, 5).size(300, 0);
        card.add(new Banner(), profile(ui, status), new Divider(),
                intensity(), presets(status), status, actions(status));
        page.add(card);
        return new SpScreen("SPUI", ui);
    }

    private static Group profile(Ui ui, Label status) {
        TextBox name = new TextBox("SniffSniff", text -> status.value = text);
        Checkbox hints = new Checkbox("Hints", true, enabled -> status.value = "Hints: " + enabled);
        Switch light = new Switch("Light", false, enabled -> ui.theme = enabled ? Theme.LIGHT : OCEAN);
        return column(new Label("Display name"), name, row(hints, light));
    }

    private static Group intensity() {
        ProgressBar meter = new ProgressBar(.65);
        Slider input = new Slider(.65, value -> meter.value = value);
        return column(new Label("Intensity"), input, meter);
    }

    private static Dropdown presets(Label status) {
        List<String> names = List.of("Compact", "Comfortable", "Wide");
        return new Dropdown(names, 1, index -> status.value = names.get(index));
    }

    private static Group actions(Label status) {
        Button apply = new Button("Apply", () -> status.value = "Applied");
        apply.style(OCEAN.toBuilder().control(0xff156052).build());
        Button close = new Button("Done", () -> net.minecraft.client.Minecraft.getInstance().gui.setScreen(null));
        return grid(2, apply, close);
    }

    private static final class Banner extends Node {
        Banner() { height = 28; }

        @Override public void paint(Canvas canvas, Theme style) {
            canvas.box(x, y, w, h, style.radius(), style.control(), style.panel());
            canvas.text("SPUI    /    Studio controls", x + style.padding(), y + 9, style.ink());
        }
    }
}
