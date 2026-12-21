# SPUI · SniffSniff Studio UI

<img src="src/main/resources/assets/spui/icon.png" width="96" alt="SPUI">

**[English](README.md) · Русский**

Клиентская библиотека для Minecraft 26.3, Fabric Loader 0.19.5 и Java 25. В версии 0.3.0 появились отдельные контейнеры, наследуемые палитры и пример пользовательского элемента.

[Руководство и миграция](docs/Guide.ru.md) · [Проверки](docs/Tests.md)

## Сборка

В Windows выполните `gradlew.bat build`, в Linux и macOS — `./gradlew build`. Результат находится в `build/libs`. Задача `runClient` открывает демо, `runClient -Psmoke` запускает клиентские проверки и завершает игру. Демо использует Fabric API 0.165.0+26.3 в среде разработки.

## Подключение

Скопируйте `spui-0.3.0+26.3.jar` в папку libs. В dependencies добавьте `implementation files('libs/spui-0.3.0+26.3.jar')`, в depends файла fabric.mod.json — `"spui": ">=0.3.0 <0.4.0"`. Установите библиотеку в папку mods клиента.

## Первый экран

Вызовите `Example.open()` в клиентском потоке.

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

## Встраивание в мод

SPUI предоставляет экспериментальные Layout.PanelScreen, Flow, Field, Range и ScrollPane. Используйте JDK 25. Пример для Fabric Loom 1.17.21. В settings.gradle добавьте `includeBuild('../SPUI-26.3')`. В build.gradle подключите артефакт без транзитивных зависимостей.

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

Для проекта без разделения исходников замените clientImplementation на implementation. При встраивании не добавляйте spui в depends, не устанавливайте отдельный JAR. Демо и его точка входа исключены.

## Лицензия

SPUI распространяется под лицензией [MIT](LICENSE). © 2026 DaPoT.

Gradle Wrapper распространяется отдельно на условиях [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0).
