# MoreFolders

**MoreFolders** — форк [ExtraFolders](https://modrinth.com/mod/extrafolders) от **xMeowwwly** для Minecraft 1.20.1 Forge.

[Скачать MoreFolders 1.2.1](https://github.com/Skeltx/MoreFolders/releases/tag/v1.2.1)

Оригинальный ExtraFolders умел загружать моды только из `mods/<подпапка>/*.jar`. MoreFolders сохраняет это поведение и добавляет:
- рекурсивный поиск модов на любую глубину (по умолчанию 16);
- настройку пути и исключений;
- загрузку модов и ресурспаков из `DLCs/<DLC>/` (`mods/*.jar` + `resourcepacks`).

> Это не официальная версия ExtraFolders. Автор оригинального мода — xMeowwwly. Форк сделан для сборки Abandoned City 2.0.

## Возможности

- `Files.walk(modsPath, maxDepth)` загружает моды из вложенных папок.
- Конфиг `config/morefolders.toml`.
- `modsPath` — корень сканирования обычных модов (относительный или абсолютный).
- `dlcsPath` — корень DLC-папок (по умолчанию `DLCs`).
- `exclude` — glob-маски для путей и файлов.
- По умолчанию исключены `Off mods`, `Off DLCs mods` и `DLC_Off`.
- Моды из `minecraft/DLCs/<DLC>/mods/*.jar` загружаются вместе с обычными модами.
- Ресурспаки из `minecraft/DLCs/<DLC>/resourcepacks` добавляются в список ресурспаков; их можно включить в настройках.
- Поддержка zip-паков и папок с `pack.mcmeta` + `assets/`.

## Установка

1. Minecraft **1.20.1**, Forge **47.4.20** (другие версии Forge не гарантируются).
2. Положите `morefolders-1.2.1.jar` в папку `mods`.
3. При первом запуске создастся `config/morefolders.toml`.

**Важно:** если используется Sinytra Connector, мод должен лежать в корне `mods`, а не во вложенной папке.

## Конфиг

`config/morefolders.toml`:

```toml
modsPath = "mods"
dlcsPath = "DLCs"
maxDepth = 16
exclude = ["**/Off mods/**", "**/Off DLCs mods/**", "**/DLC_Off/**"]
```

- `modsPath` — относительный путь от папки игры или абсолютный (например `"D:/MinecraftMods"`).
- `dlcsPath` — папка с DLC; внутри ожидается `<DLC>/mods/*.jar` и `<DLC>/resourcepacks`.
- `maxDepth` — глубина поиска, от 1 до 256.
- `exclude` — glob-маски; проверяются путь относительно игры и имя файла.

## Ресурспаки DLC

Структура:

```text
minecraft/
  DLCs/
    Visual DLC/
      mods/
        SomeMod.jar
      resourcepacks/
        SomePack.zip
        FolderPack/
          pack.mcmeta
          assets/
```

Моды из `DLCs/<DLC>/mods` загружаются наравне с обычными модами (для обратной совместимости jar-файлы прямо в корне DLC тоже читаются). Ресурспаки добавляются в список с названием `DLC: <DLC> / <pack>`; автоматически они **не включаются**. Папки `DLC_Off` пропускаются.

## Сборка

```bash
./gradlew build
```

Готовый jar: `build/libs/morefolders-1.2.1.jar`.

## Лицензии

- **Код MoreFolders:** MIT. Оригинальный ExtraFolders — Copyright (c) xMeowwwly. MoreFolders — Copyright (c) 2026 Skeltx. См. [LICENSE](LICENSE).
- **Оригинальные материалы VISION DLC** (конфиги, тексты, иконки, обложки, README): лицензия [VISION DLC License 1.0](LICENSE-VISION-DLC.md). Использование и редактирование для себя разрешено; публичное распространение оригинала или изменённых версий запрещено.
- **Сторонние моды и ресурспаки** остаются под своими лицензиями; эта лицензия их не заменяет.
