# SPUI 0.3.0 • Отчёт и план ручной проверки

Исходная ревизия SniffSniff-Studio/SPUI — 178853172b75b9a1c6b603b523e8eebae180c4dd. Windows, Java 25, Minecraft 26.3, Fabric Loader 0.19.5, Loom 1.17.21. Локальная сборка без публикации.

## Результаты анализа и изменения

| Проблема | Изменение |
|---|---|
| Group управлял фоном, прокруткой и размещением через флаги | Общая геометрия осталась в Group. Panel рисует фон, ScrollContainer владеет смещением и пределом. Узлы проверяют принадлежность дереву. |
| Цвета состояний вычислялись из одной пары, размеры элементов были фиксированы | Theme.Builder и toBuilder создают неизменяемые палитры с отдельными цветами, отступом текста и размером бегунка. Обновлены Node.surface, TextBox, Dropdown, Slider. |
| SpScreen и Ui.render оба пересчитывали размеры | Убран второй вызов resize в мосте. Ui.render продолжает выполнять компоновку для изменяемых полей. |
| Тесты затрудняли чтение Demo | DemoChecks хранит клиентскую проверку. Demo разделён на профиль, регулятор, список и кнопки. Добавлен Banner. |
| Примеры не проверялись компилятором | Оба README используют исходник Example.java из тестового набора. Добавлена проверка упакованной библиотеки. |

Удалены Group.panel() и Group.scroll(). Добавлены Group.add(Node...), padding, Node.parentNode(), Ui(root, theme). Старый конструктор Theme сохранён, состав record расширен. При повторном присоединении корня возникает исключение. [Инструкция миграции](Guide.ru.md). Нативный Layout изучен и проверен с потребителем, его API сохранён.

## Выполненные проверки

| Проверка | Результат |
|---|---|
| gradlew.bat --offline build | Успех. Скомпилированы библиотека, демо, Example и тесты. |
| uiTest и packagedUiTest с включёнными assertions | Успех для классов сборки и отдельно для готового JAR. Ввод Unicode, клавиатура и мышь, захват, отмена, вложенность, порядок слоёв, grid, flow, границы прокрутки, фокус, стили, обрезка, анимация наведения, пользовательский узел и отрисовка виджетов. |
| 500 элементов, окно 320 × 180, 60 прокруток | 461 вызов пользовательской отрисовки. Измерено число вызовов Canvas на уровне узлов, без измерения времени GPU или FPS. |
| gradlew.bat --offline runClient -Psmoke | Minecraft запустил демо и напечатал SPUI client smoke checks passed. Проверены основные кнопки мыши, активация клавишей, переключатель, текст, ползунок, список, колесо, resize, removed и повторный init. |
| Копия SPWorlds Pay 0.3.5-pbeta с обеими зависимостями 0.3.0+26.3 | build runClientGameTest -x downloadAssets в offline-режиме завершились успешно. verifyDistribution выполнен. Loom загрузил SPUI отдельным модом версии 0.3.0+26.3. Исходный проект Pay не изменялся. |
| Встроенный JAR Pay | 49 классов совпали по пути и CRC32. Один fabric.mod.json, LICENSE_SPUI.txt, без Demo*, assets/spui и повторов путей. UiTest с -ea и classpath только из тестовых классов и JAR Pay прошёл. |

SHA-256 spui-0.3.0+26.3.jar — 3FE2224BCAE469C768BE374F85F94AA7E8A139A16E81DF24880394BF53F807AB.

## Ограничения и ручная проверка

Запуск из обычного лаунчера с упакованным модом, длительный анализ памяти, визуальная оценка анимаций и сочетания разных встроенных версий не выполнялись. В клиентском логе Pay было предупреждение об ошибке настройки анизотропной фильтрации, Gradle сообщил об устаревших возможностях для Gradle 10. Успешная сборка не гарантирует совместимость с Gradle 10.

1. В отдельном профиле Fabric 26.3 установить потребитель с внешней зависимостью и один SPUI. В другом профиле установить вариант со встроенными классами без отдельного SPUI. Проверить список модов, отсутствие ошибок загрузки и одинаковую работу формы.
2. Запустить runClient. На двух масштабах GUI изменить ширину окна, проверить рамки, градиент, обрезку текста и положение ползунка. Переключить Light, убедиться, что Apply сохраняет локальную палитру.
3. Открыть список, нажать Esc, затем Tab и Shift+Tab. Увести указатель с зажатой кнопкой за пределы формы и отпустить. Проверить, что действие не выполнено повторно.
4. Вложить ограниченный по высоте ScrollContainer в прокручиваемую страницу. На границах проверить передачу колеса родителю и видимость сфокусированного элемента.
5. Переключить окно во время перетаскивания, вернуться, закрыть и повторно открыть экран. Проверить отсутствие залипшего ввода. Повторить 100 раз с профилировщиком и проверить удерживаемые ссылки.

## English summary

The core and packaged assertion suites, Fabric client smoke test and SPWorlds Pay development client suite passed. Both README examples match the compiled Example.java. A scrolling workload painted 461 visible controls across 60 frames with 500 rows. No FPS or heap measurement was performed. The embedded host archive matched all 49 non-demo classes by name and CRC32 and passed UiTest directly. The development client loaded SPUI separately. Production launcher profiles, mixed embedded versions, visual review and long-running memory checks remain manual.

For manual QA, compare standalone and embedded profiles separately. Resize at two GUI scales, switch palettes, inspect clipping and focus, drag outside controls, test nested wheel handoff and Tab traversal, switch windows mid-drag and repeat open/close cycles under a profiler.
