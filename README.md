# SPUI · SniffSniff Studio UI

<img src="src/main/resources/assets/spui/icon.png" width="96" alt="SPUI">

[Download SPUI 0.2.0 for Minecraft 26.3](https://github.com/SniffSniff-Studio/SPUI/raw/refs/heads/main/dist/spui-0.2.0%2B26.3.jar)

**English** · [Русский](README.ru.md)

SPUI is a client-side UI library for Fabric mods. Build Minecraft screens from Java components, arrange them in nested containers and handle input through callbacks.

Version 0.2.0 targets Minecraft 26.3, Java 25 and Fabric Loader 0.19.5. This build targets Minecraft 26.3 only.

## What's new in 0.2.0

- Fixed mouse and keyboard handling for Minecraft 26.3. Use `InputConstants.MOUSE_BUTTON_LEFT`, `KeyEvent.isSelection()` and `KeyEvent.hasShiftDown()` in custom handlers. Legacy GLFW numeric codes are incompatible.
- Added [Layout](src/main/java/studio/sniffsniff/spui/Layout.java) for styled Minecraft text, scrolling, overlays and nine-patch textures.
- Choose one installation method per mod: standalone or embedded.

### Choosing an API

Use `SpScreen` with a `Ui.Node` tree for lightweight screens. For native input, extend `Layout.PanelScreen` and implement `build(Layout.Flow root)`. The two trees use different node types. `Layout.Field` wraps Minecraft's EditBox for selection and clipboard support. `Layout.Range` supports minimum, maximum, step and a separate commit callback. Layout is experimental.

## Build and preview

Run `./gradlew.bat build` on Windows or `./gradlew build` on Linux and macOS. The project uses Gradle 9.5.1 and Loom 1.17.21. The first build requires network access. The build runs the assertion-based `uiTest` task and writes the library and source JARs to `build/libs`.

Run `./gradlew runClient` to open the demo when the title screen loads. Press Esc to close it. The demo uses Fabric API 0.165.0+26.3 for client tick events and only starts in development. Normal installations do not open a screen automatically.

Run `./gradlew runClient -Psmoke` to exercise input handlers and resizing inside Minecraft. A successful run prints `SPUI client smoke checks passed` and exits. On Windows use `./gradlew.bat` for these commands.

## Add SPUI to a mod

Copy `spui-0.2.0+26.3.jar` into the client project's `libs` directory. Add the following dependency to the Fabric Loom build for 26.3.

```groovy
dependencies {
    implementation files('libs/spui-0.2.0+26.3.jar')
}
```

Add `"spui": ">=0.2.0"` to the `depends` object in `fabric.mod.json`. Install the separate library JAR in the client's `mods` directory. Keep screen code out of server entry points.

## Create a screen

Call `Example.open()` on the Minecraft client thread.

```java
import net.minecraft.client.Minecraft;
import studio.sniffsniff.spui.*;
import static studio.sniffsniff.spui.Ui.*;

class Example {
    static void open() {
        Label message = new Label("Enter a name");
        TextBox name = new TextBox("", s -> message.value = s);
        Group body = column(message, name,
            row(new Button("Clear label", () -> message.value = ""),
                new Button("Close", () -> Minecraft.getInstance().gui.setScreen(null))))
            .panel().spacing(12, 6);
        Ui ui = new Ui(column(body.size(260, 0)).align(Align.CENTER).scroll());
        ui.theme = Theme.DARK;
        Minecraft.getInstance().gui.setScreen(new SpScreen("Example", ui));
    }
}
```

## Components and layout

- Use `column` and `row` for stacks, `grid(2, ...)` for two columns and `flow` for wrapping. In `overlay`, the last child is drawn on top and receives pointer hits first.
- Configure a group with `panel()`, `scroll()`, `spacing(padding, gap)` and `align(Align.CENTER)`. Give nested scroll areas a bounded height. Sizes and margins use logical GUI pixels. With `size(width, height)`, zero width fills available space and zero group height fits the content.
- Controls include Label, Button, Checkbox, Switch, TextBox, Slider, Dropdown, ProgressBar, Image, Divider and Spacer. Image accepts a resource identifier such as `studio:textures/gui/logo.png`. Dropdown takes a nonempty list and a zero-based index. It expands in place.
- Slider and ProgressBar use values from 0 to 1. Connect them with `new Slider(0.5, v -> progress.value = v)`. Constructor callbacks receive changes directly.
- Tab and Shift+Tab move focus. Enter and Space activate buttons. Arrow keys adjust sliders and navigate lists. Esc collapses the list. Wheel events pass to an outer scroll area at the inner boundary.
- TextBox supports single-line Unicode input, Home, End, arrows, Delete and Backspace. Selection and clipboard operations are not implemented yet.

## Architecture and styling

Each Ui owns its Node tree, focus, pointer capture and theme. SpScreen forwards Minecraft events, preserves state on resize and releases capture on close. Its Painter implements Canvas with GuiGraphicsExtractor. The Ui core has no Minecraft imports. When porting, review SpScreen, Layout, Demo, the build and Fabric metadata.

Choose Theme.DARK, Theme.LIGHT or a custom Theme with ARGB colors and a corner radius. Apply `style(theme)` to a subtree. The hover value animates between 0 and 1. Screens fade in over 200 ms.

For custom drawing, use `new CustomComponent((g,n) -> g.box(n.x,n.y,n.w,n.h,5,0xff207975,0xff244168))`. For an interactive control, extend Node, set `focusable = true` and override paint, down, drag, up, key or type. Canvas clips drawing to node bounds. Pair each additional clip with pop.

See [Demo.java](src/main/java/studio/sniffsniff/spui/Demo.java) for a complete example.

## Embedding in a mod

SPUI exposes experimental Layout.PanelScreen, Flow, Field, Range and ScrollPane APIs. Use JDK 25 and Fabric Loom 1.17.21. Add `includeBuild('../SPUI')` to settings.gradle, then add the following to build.gradle.

```groovy
configurations { embeddedUi { transitive = false } }
dependencies {
    clientImplementation 'studio.sniffsniff:spui:0.2.0+26.3'
    embeddedUi 'studio.sniffsniff:spui:0.2.0+26.3'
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
