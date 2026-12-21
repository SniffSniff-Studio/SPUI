# SPUI · SniffSniff Studio UI

<img src="src/main/resources/assets/spui/icon.png" width="96" alt="SPUI">

**English · [Русский](README.ru.md)**

Client UI library for Minecraft 26.3, Fabric Loader 0.19.5 and Java 25. Version 0.3.0 introduces distinct containers, inherited palettes and a custom component example.

[Guide and migration](docs/Guide.md) · [Test report](docs/Tests.md)

### Choosing an API

Use `SpScreen` with a `Ui.Node` tree for lightweight screens. For native input, extend `Layout.PanelScreen` and implement `build(Layout.Flow root)`. The two trees use different node types. `Layout.Field` wraps Minecraft's EditBox for selection and clipboard support. `Layout.Range` supports minimum, maximum, step and a separate commit callback. Layout is experimental.

## Build and preview

Run `./gradlew.bat build` on Windows or `./gradlew build` on Linux and macOS. The project uses Gradle 9.5.1 and Loom 1.17.21. The first build requires network access. The build runs the assertion-based `uiTest` task and writes the library and source JARs to `build/libs`.

Run `./gradlew runClient` to open the demo when the title screen loads. Press Esc to close it. The demo uses Fabric API 0.165.0+26.3 for client tick events and only starts in development. Normal installations do not open a screen automatically.

Run `./gradlew runClient -Psmoke` to exercise input handlers and resizing inside Minecraft. A successful run prints `SPUI client smoke checks passed` and exits. On Windows use `./gradlew.bat` for these commands.

## Add SPUI to a mod

Copy `spui-0.3.0+26.3.jar` into the client project's `libs` directory. Add the following dependency to the Fabric Loom build for 26.3.

```groovy
dependencies {
    implementation files('libs/spui-0.3.0+26.3.jar')
}
```

Add `"spui": ">=0.3.0 <0.4.0"` to the `depends` object in `fabric.mod.json`. Install the separate library JAR in the client's `mods` directory. Keep screen code out of server entry points.

## Create a screen

Call `Example.open()` on the Minecraft client thread.

```java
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
```

## Embedding in a mod

SPUI exposes experimental Layout.PanelScreen, Flow, Field, Range and ScrollPane APIs. Use JDK 25 and Fabric Loom 1.17.21. Add `includeBuild('../SPUI-26.3')` to settings.gradle, then add the following to build.gradle.

```groovy
configurations { embeddedUi { transitive = false } }
dependencies {
    clientImplementation 'studio.sniffsniff:spui:0.3.0+26.3'
    embeddedUi 'studio.sniffsniff:spui:0.3.0+26.3'
}
jar {
    dependsOn configurations.embeddedUi
    from({ configurations.embeddedUi.collect { zipTree(it) } }) {
        include 'studio/sniffsniff/spui/**', 'LICENSE'
        exclude '**/Demo*.class'
        rename 'LICENSE', 'LICENSE_SPUI.txt'
    }
}
```

Use implementation instead of clientImplementation for unsplit projects. Embedded builds must omit spui from depends and do not require a separate installation. The demo entrypoint is excluded.

## License

[MIT](LICENSE) © 2026 DaPoT. The Gradle Wrapper is distributed under the [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0).
