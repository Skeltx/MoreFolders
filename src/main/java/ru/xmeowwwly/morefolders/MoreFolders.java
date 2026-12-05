package ru.xmeowwwly.morefolders;

import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.FilePackResources;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.stream.Stream;

@Mod(MoreFolders.MOD_ID)
public class MoreFolders {
    public static final String MOD_ID = "morefolders";

    public MoreFolders() {
        System.out.println("[MoreFolders] Mod loaded, registering pack finder");
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        bus.addListener(this::onAddPackFinders);
    }

    private void onAddPackFinders(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.CLIENT_RESOURCES) {
            return;
        }

        Path gameDir = FMLPaths.GAMEDIR.get();
        event.addRepositorySource(consumer -> {
            addRegularResourcePacks(gameDir.resolve("resourcepacks"), consumer);
            addDlcResourcePacks(gameDir.resolve("DLCs"), consumer);
        });
    }

    private void addRegularResourcePacks(Path resourcePacks, Consumer<Pack> consumer) {
        if (!Files.isDirectory(resourcePacks)) {
            return;
        }
        try (Stream<Path> stream = Files.walk(resourcePacks, 2)) {
            stream
                    .filter(path -> path.getParent() != null && !path.getParent().equals(resourcePacks))
                    .filter(path -> path.toString().toLowerCase(Locale.ROOT).endsWith(".zip"))
                    .filter(this::isValidZipPack)
                    .forEach(path -> {
                        String fileName = path.getFileName().toString();
                        String id = "more_" + sanitize(fileName);
                        addPack(id, "More: " + fileName, path, consumer);
                    });
        } catch (IOException e) {
            System.err.println("[MoreFolders] Error scanning resourcepacks: " + e.getMessage());
        }
    }

    /**
     * Scans <game>/DLCs/<DLC>/resourcepacks for both zip packs and folder packs.
     * Packs are only registered in the resource-pack list; they are not auto-enabled.
     */
    private void addDlcResourcePacks(Path dlcs, Consumer<Pack> consumer) {
        if (!Files.isDirectory(dlcs)) {
            return;
        }
        try (Stream<Path> stream = Files.walk(dlcs, 4)) {
            stream
                    .filter(path -> !path.equals(dlcs))
                    .filter(path -> {
                        String name = dlcs.relativize(path).getName(0).toString();
                        return !name.equalsIgnoreCase("DLC_Off") && !name.equalsIgnoreCase("DLCoff");
                    })
                    .filter(this::isDirectResourcePackChild)
                    .filter(this::isValidPack)
                    .forEach(path -> {
                        String dlcName = dlcs.relativize(path).getName(0).toString();
                        String fileName = path.getFileName().toString();
                        String id = "more_dlc_" + sanitize(dlcName) + "_" + sanitize(fileName);
                        addPack(id, "DLC: " + dlcName + " / " + fileName, path, consumer);
                    });
        } catch (IOException e) {
            System.err.println("[MoreFolders] Error scanning DLCs: " + e.getMessage());
        }
    }

    private boolean isDirectResourcePackChild(Path path) {
        Path parent = path.getParent();
        return parent != null
                && parent.getFileName() != null
                && parent.getFileName().toString().equals("resourcepacks");
    }

    private boolean isValidPack(Path path) {
        if (Files.isDirectory(path)) {
            return Files.exists(path.resolve("pack.mcmeta")) && Files.isDirectory(path.resolve("assets"));
        }
        return path.toString().toLowerCase(Locale.ROOT).endsWith(".zip") && isValidZipPack(path);
    }

    private void addPack(String id, String title, Path path, Consumer<Pack> consumer) {
        Pack pack;
        if (Files.isDirectory(path)) {
            pack = Pack.readMetaAndCreate(
                    id,
                    Component.literal(title),
                    false,
                    name -> new PathPackResources(name, path, false),
                    PackType.CLIENT_RESOURCES,
                    Pack.Position.TOP,
                    PackSource.DEFAULT
            );
        } else {
            pack = Pack.readMetaAndCreate(
                    id,
                    Component.literal(title),
                    false,
                    name -> new FilePackResources(name, path.toFile(), false),
                    PackType.CLIENT_RESOURCES,
                    Pack.Position.TOP,
                    PackSource.DEFAULT
            );
        }
        if (pack != null) {
            consumer.accept(pack);
            System.out.println("[MoreFolders] Added resource pack: " + title + " (" + path + ")");
        }
    }

    private boolean isValidZipPack(Path path) {
        try (FileSystem zipFs = FileSystems.newFileSystem(path, (ClassLoader) null)) {
            return Files.exists(zipFs.getPath("/assets"));
        } catch (IOException e) {
            return false;
        }
    }

    private static String sanitize(String value) {
        String sanitized = value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "");
        return sanitized.isEmpty() ? "pack" : sanitized;
    }
}
