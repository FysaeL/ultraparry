# Ultra Parry Respawn

Клиентский мод для **Minecraft 26.3 (Fabric)**: смерть в стиле игры **ULTRAKILL**

## Установка

1. Скачай `ultraparry-*.jar` из раздела [Releases](../../releases).
2. Положи его в папку `mods` инстанса **Minecraft 26.3** с **Fabric Loader 0.20.1** или новее.
3. Необязательно: поставь **Mod Menu** и **Cloth Config**, тогда появится экран настроек.

Fabric API моду не нужен. Работает только на клиенте.

## Сборка из исходников

Нужен JDK 25.

```bash
./gradlew build
```

Готовый мод появится в `build/libs/`. Исходники лежат в `src/client/java/dev/ultraparry/`, звуки, кадры и шрифт — в `src/main/resources/assets/ultraparry/`.

## Благодарности

- **ULTRAKILL** - игра **Hakita** (Arsi Patala), издатель **New Blood Interactive**. Все звуки, анимация фидбэкера, череп и текст экрана смерти принадлежат им. Без ULTRAKILL этого мода бы не было - купите игру, она того стоит.
- Анимация парирования взята из ролика [ULTRAKILL Parry Green Screen](https://www.youtube.com/watch?v=h9J2Ze3pgB4).
- Звуки и череп экрана смерти взяты из роликов [New ULTRAKILL death screen](https://www.youtube.com/watch?v=xNILjlbmz7k), [Ultrakill Revamp New Death screen](https://www.youtube.com/watch?v=SHBPhgqX72o) и [New Death Screen - Ultrakill](https://www.youtube.com/shorts/hUPM011108I).
- Шрифт **VCR OSD Mono** - Riciery Leal (mrmanet).
