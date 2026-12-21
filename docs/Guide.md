# SPUI 0.3.0 developer guide

[Русский](Guide.ru.md) · [Build and install](../README.md) · [Tests](Tests.md)

## Getting started

Copy [Example.java](../src/test/java/Example.java) into your client sources, add your package declaration and call `Example.open()` on the client thread. Type in the field to change the label. Apply updates the label locally. Connect the callback to your configuration service to persist changes.

## Installation

Follow one [README setup](../README.md). Standalone uses the JAR in build/libs, a Fabric dependency and a client installation. For embedding, adjust the includeBuild path to your checkout. The split Loom example compiles against the library and copies classes plus the renamed MIT license into the host. Demo classes, SPUI assets and SPUI metadata stay out. Development runs may still load the dependency separately. Inspect the distribution before shipping.

Unpacking two copies into the same Java package risks class conflicts. Prefer one shared standalone version when multiple mods use SPUI. Private copies in such packs require relocating the package and corresponding host references. The example jar task does not relocate.

## Architecture

Each Ui owns its root, focus and pointer capture. A node measures content with measure, its parent assigns bounds, and Ui invokes paint inside the ancestor clips. SpScreen bridges Minecraft events and drawing. Coordinates use logical GUI pixels. A node has one parent, and a root belongs to one Ui.

## Components

| Ui type | API |
|---|---|
| Node | size(width, height), margin(px), style(theme), parentNode(), contains(x,y). Resolved bounds are x, y, w and h. |
| Group | add(node), add(first, second, …), padding(px), spacing(padding, gap), align(Align). |
| Panel | Paints a framed background. Defaults to a column of children. |
| ScrollContainer | Vertical viewport. offset() reports the current pixel displacement. |
| Label, Button | Change value to update text. Button(text, action) invokes a Runnable. Call activate() for programmatic activation. |
| Checkbox, Switch | Pass a caption, initial state and Consumer<Boolean>. Read checked for current state. |
| TextBox | Pass initial text and Consumer<String>. Read value(). Supports Unicode, arrows, Home, End, Backspace and Delete. Use Layout.Field for clipboard support. |
| Slider, ProgressBar | value ranges from 0 to 1. Slider accepts a DoubleConsumer and responds to arrow keys. |
| Dropdown | Supply a nonempty string list, valid zero-based index and IntConsumer. Read index() and expanded(). |
| Image | Supply an identifier such as mymod:textures/gui/logo.png and set size. |
| Spacer, Divider | Fixed vertical space and a one-pixel rule. |
| CustomComponent | Pass a BiConsumer receiving Canvas and the component for display-only drawing. |

## Layout system

column stacks vertically, row allocates horizontal space, grid(2, …) splits the width into two columns and flow wraps fixed-width items. overlay paints in insertion order and hits the topmost node first. Zero width fills available space, zero group height fits content. Align.START, CENTER and END position items within spare space. Nest row or grid inside a Panel for mixed layouts.

## Input and events

SpScreen forwards primary mouse events. Ui.Button fires on release over the same button. Captured controls continue receiving drags outside their bounds. Tab and Shift+Tab traverse focus. Enter or Space activates buttons. Escape collapses an expanded dropdown before exiting. Call blur() on close in a custom bridge. Callbacks live with their nodes. Manage external event subscriptions in the host.

## Styling

Build a Theme once at screen creation. background fills the screen, panel and border frame cards, control, hover, pressed and accent style interaction states. foreground sets ink(). Colors use ARGB. radius controls corners, padding adjusts field and dropdown text, sliderThumb sets the knob size. Set container spacing separately. Pass the built palette to Ui(root, theme). Derive overrides with theme.toBuilder(). Apply style(theme) to any subtree and style(null) to inherit again. Assign ui.theme to change the screen on the next draw.

## Scrolling

The root viewport fills the screen. Give a nested ScrollContainer bounded height with size(0, 120). Place a heading before the viewport in a column to keep it fixed. Wheel events bubble at the boundary. Tab reveals the focused control. The Ui scrollbar indicates position. Layout.ScrollPane additionally supports dragging.

## Custom components

See Badge in [Example.java](../src/test/java/Example.java). Override paint(Canvas, Theme), draw relative to x and y, and respect w and h. Canvas exposes box, text, width, image, clip and pop. Balance extra clips with pop in finally. For interaction set focusable and override down, drag, up, key or type. Ui.key accepts internal IDs mapped by SpScreen.keyPressed. Native Layout handlers use KeyEvent helpers and InputConstants.

## Screen management and native Layout

SpScreen retains the tree across resizes. Closing clears focus and capture. To return to a previous screen, retain it and pass it to Minecraft.getInstance().gui.setScreen instead of null.

For native text extend Layout.PanelScreen and implement build(Flow root). Keep state in screen fields because init rebuilds this tree. Layout.Element and Ui.Node are separate types. Layout.Flow supports child, horizontalSizing, verticalSizing, margins and surface. Sizing exposes fixed, fill, content and expand. Caption renders a Component, Action supports active and onPress, Field wraps EditBox and Range provides a slider base. Space fills unused space. ScrollPane supports scrollTo, Overlay supports closeOnClick and NinePatchTexture.draw renders scalable textures. Ui palettes do not automatically apply to Layout.

## Migration from 0.2

Recompile consumers. Group.panel() and Group.scroll() were removed. Replace column(a,b).panel() with new Panel(a,b) and column(a,b).scroll() with new ScrollContainer(a,b). Combine both with new ScrollContainer(new Panel(a,b)). Pass Ui.Layout.ROW first for horizontal panels. Declare a Panel variable before calling spacing, which returns Group. The six-argument Theme constructor remains available. Give each Ui a unique root. SPWorlds Pay only needs both Gradle dependency versions updated. Layout signatures are unchanged.

## Examples

[Example.java](../src/test/java/Example.java) compiles with tests. [Demo.java](../src/main/java/studio/sniffsniff/spui/Demo.java) demonstrates a linked slider and progress bar, palette switching and nested forms. [DemoChecks.java](../src/main/java/studio/sniffsniff/spui/DemoChecks.java) includes a minimal native PanelScreen with an Action.
