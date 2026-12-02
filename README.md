# MoreFolders

**MoreFolders** — форк [ExtraFolders](https://modrinth.com/mod/extrafolders) от **xMeowwwly** для Minecraft 1.20.1 Forge.

[Скачать MoreFolders 1.1.1](https://github.com/Skeltx/MoreFolders/releases/tag/v1.1.1)

Оригинальный ExtraFolders умеет читать только `mods/<подпапка>/*.jar`. MoreFolders читает вложенные папки любой разумной глубины, умеет исключать отдельные пути и может брать моды из папки вне `mods` — всё через конфиг.

> Это не официальный апдейт ExtraFolders. Автор оригинала — xMeowwwly. Форк сделан для сборки Abandoned City 2.0.

## Что изменено

- `Files.walk(mods, 2)` заменён на настраиваемую глубину (`maxDepth`, по умолчанию 16).
- Добавлен конфиг `config/morefolders.toml`.
- `modsPath` — можно указать другую папку, относительную или абсолютную.
- `exclude` — glob-маски для путей и имён файлов.
- По умолчанию исключены `Off mods` и `Off DLCs`, чтобы выключенные моды не включались случайно.
- Название мода, mod id и лог-префикс: `MoreFolders` / `morefolders` / `[MoreFolders]`.

## Установка

1. Minecraft **1.20.1**, Forge **47.4.20** (другие версии Forge не тестировались).
2. Положить `morefolders-1.1.1.jar` в папку `mods`.
3. Запустить игру один раз — создастся `config/morefolders.toml`.

**Важно:** если используешь Sinytra Connector, он должен лежать в корне `mods`, а не во вложенной папке.

## Конфиг

`config/morefolders.toml`:

```toml
modsPath = "mods"
maxDepth = 16
exclude = ["**/Off mods/**", "**/Off DLCs mods/**"]
```

- `modsPath` — относительный путь от папки игры или абсолютный (например `"D:/MinecraftMods"`). Если указать внешнюю папку, стандартная `mods` всё равно грузится Forge; чтобы грузить **только** внешнюю, оставь `mods` пустой.
- `maxDepth` — глубина обхода, от 1 до 256.
- `exclude` — glob-маски. Проверяются путь относительно папки игры и имя файла. Примеры: `"**/client-only/**"`, `"**/test/*.jar"`.

В логе при запуске будет строка:

```text
[MoreFolders] Scanning ...\mods (depth 16, excludes 2)
```

## Сборка

```bash
./gradlew build
```

Готовый jar: `build/libs/morefolders-1.1.1.jar`.

## Лицензия

MIT. Оригинальный ExtraFolders — Copyright (c) xMeowwwly. Изменения MoreFolders — Copyright (c) 2026 Skeltx. См. [LICENSE](LICENSE).
