# SPUI · SniffSniff Studio UI

<img src="src/main/resources/assets/spui/icon.png" width="96" alt="SPUI">

[Скачать SPUI 0.2.0 для Minecraft 26.3](https://github.com/SniffSniff-Studio/SPUI/raw/refs/heads/main/dist/spui-0.2.0%2B26.3.jar)

[English](README.md) · **Русский**

Клиентская UI-библиотека для Minecraft 26.3, Java 25 и Fabric Loader 0.19.5. Версия 0.2.0. Поддерживается только Minecraft 26.3.

## Что изменилось в 0.2.0

- Исправлена обработка кликов и клавиатуры Minecraft 26.3. Для собственных обработчиков используйте `InputConstants.MOUSE_BUTTON_LEFT`, `KeyEvent.isSelection()` и `KeyEvent.hasShiftDown()`. Старые числовые коды GLFW здесь не подходят.
- Добавлен [Layout](src/main/java/studio/sniffsniff/spui/Layout.java) для экранов с форматированными строками Minecraft, прокруткой, всплывающими панелями и текстурами из девяти сегментов.
- Можно подключать библиотеку отдельным модом или встраивать её в JAR. Выберите один способ.

### Выбор API

Для простых экранов используйте `SpScreen` и дерево `Ui.Node`. Для нативного ввода наследуйте `Layout.PanelScreen` и заполните `build(Layout.Flow root)`. Эти деревья компонентов несовместимы друг с другом. У `Layout.Field` внутри стандартный Minecraft EditBox с выделением и буфером обмена. `Layout.Range` поддерживает минимум, максимум, шаг и отдельный обработчик завершения изменения. API Layout пока экспериментальный.

## Сборка

В корне проекта на Windows выполните `./gradlew.bat build`. Для Linux и macOS используйте `sh gradlew build`. Gradle 9.5.1 и Loom 1.17.21. Для первой сборки нужен доступ к репозиториям. Основной JAR появится в build/libs. Задача uiTest выполняет тесты с включёнными Java assertions и входит в build.

Команда `./gradlew.bat runClient` открывает демо после появления главного меню. Esc закрывает экран. Для проверки обработчиков в клиенте используйте `./gradlew.bat runClient -Psmoke`. Признак успеха — строка «SPUI client smoke checks passed» и завершение клиента. При первом запуске могут потребоваться ресурсы игры. Fabric API 0.165.0+26.3 используется для события тика в демо. В обычной игре библиотека сама экраны не открывает.

## Подключение

Скопируйте spui-0.2.0+26.3.jar в libs клиентского проекта Fabric Loom для 26.3. В dependencies добавьте `implementation files('libs/spui-0.2.0+26.3.jar')`. В depends файла fabric.mod.json укажите `"spui": ">=0.2.0"` и установите отдельный JAR SPUI в mods клиента. Не помещайте классы интерфейса в серверную точку входа.

Пример из клиентского обработчика в потоке игры

```java
import net.minecraft.client.Minecraft;
import studio.sniffsniff.spui.*;
import static studio.sniffsniff.spui.Ui.*;

// Внутри метода
Label message = new Label("Введите имя");
TextBox name = new TextBox("", s -> message.value = s);
Group body = column(message, name,
    row(new Button("Очистить подпись", () -> message.value = ""),
        new Button("Закрыть", () -> Minecraft.getInstance().gui.setScreen(null))))
    .panel().spacing(12, 6);
Ui ui = new Ui(column(body.size(260, 0)).align(Align.CENTER).scroll());
ui.theme = Theme.DARK;
Minecraft.getInstance().gui.setScreen(new SpScreen("Пример", ui));
```

## Архитектура и расширение

Ui хранит дерево Node, фокус, захват мыши и тему конкретного экрана. SpScreen передаёт события игрового клиента, сохраняет состояние при изменении окна и освобождает захват при закрытии. Painter реализует Canvas через GuiGraphicsExtractor. При переносе на другую версию проверьте SpScreen, Layout, Demo, сборку и метаданные Fabric. Ядро Ui не импортирует Minecraft.

- column и row размещают элементы по вертикали и горизонтали. grid(2, ...) создаёт две колонки, flow переносит элементы, overlay рисует слои в порядке добавления. Верхний узел под курсором получает событие первым.
- У Group есть panel(), scroll(), spacing(внутренний отступ, промежуток) и align(Align.CENTER). Для вложенной прокрутки задайте ограниченную высоту. Размеры задаются в логических пикселях GUI через size(ширина, высота). Нулевая ширина занимает свободное место, нулевая высота группы вычисляется по содержимому. margin задаёт внешний отступ.
- Label, Button, Checkbox, Switch, TextBox, Slider, Dropdown, ProgressBar, Image, Divider и Spacer показаны в исходниках Ui. Для Image передайте полный идентификатор текстуры, например `studio:textures/gui/logo.png`. Slider и ProgressBar используют диапазон 0…1. Dropdown принимает непустой список и индекс с нуля, при открытии увеличивает высоту.
- Tab и Shift+Tab перемещают фокус. Enter и пробел активируют кнопки. Стрелки меняют ползунок и выбор в списке. Esc сворачивает список. TextBox поддерживает однострочный ввод Unicode, Home, End, стрелки, Delete и Backspace. Выделение и буфер обмена пока отсутствуют.
- Обработчики передаются в конструкторы. Пример связи компонентов — `new Slider(0.5, v -> progress.value = v)`. Колесо передаётся наружу при достижении края вложенной области.
- Theme.DARK и Theme.LIGHT можно заменить собственным Theme с цветами ARGB и радиусом. Метод style задаёт тему поддерева. Поле hover плавно меняется от 0 до 1. SpScreen проявляет экран за 200 мс.
- Для собственной отрисовки используйте `new CustomComponent((g,n) -> g.box(n.x,n.y,n.w,n.h,5,0xff207975,0xff244168))`. Для интерактивного элемента наследуйте Node, задайте focusable=true и переопределите paint, down, drag, up, key или type. Canvas ограничивает рисование границами узла. Балансируйте собственные clip и pop.

Полный пример находится в Demo.java.

## Встраивание в мод

SPUI предоставляет экспериментальные Layout.PanelScreen, Flow, Field, Range и ScrollPane. Используйте JDK 25. Пример для Fabric Loom 1.17.21. В settings.gradle добавьте `includeBuild('../SPUI')`. В build.gradle подключите артефакт без транзитивных зависимостей.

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

Для проекта без разделения исходников замените clientImplementation на implementation. При встраивании не добавляйте spui в depends, не устанавливайте отдельный JAR. Демо и его точка входа исключены.

## Лицензия

SPUI распространяется под лицензией [MIT](LICENSE). © 2026 DaPoT.

Gradle Wrapper распространяется отдельно на условиях [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0).
