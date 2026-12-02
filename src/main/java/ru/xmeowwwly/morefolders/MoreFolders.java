package ru.xmeowwwly.morefolders;

import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.FilePackResources;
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
import java.util.stream.Stream;

@Mod(MoreFolders.MOD_ID)
public class MoreFolders {
    public static final String MOD_ID = "morefolders";

    public MoreFolders() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        bus.addListener(this::onAddPackFinders);
    }

    private void onAddPackFinders(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.CLIENT_RESOURCES) {
            return;
        }
        Path resourcePacks = FMLPaths.GAMEDIR.get().resolve("resourcepacks");
        if (!Files.exists(resourcePacks)) {
            return;
        }
        event.addRepositorySource(consumer -> {
            try (Stream<Path> stream = Files.walk(resourcePacks, 2)) {
                stream
                        .filter(path -> !path.getParent().equals(resourcePacks))
                        .filter(path -> path.toString().toLowerCase().endsWith(".zip"))
                        .filter(this::isValidResourcePack)
                        .forEach(path -> {
                            String fileName = path.getFileName().toString();
                            String id = "more_" + fileName.toLowerCase().replaceAll("[^a-z0-9_]", "");
                            Pack pack = Pack.readMetaAndCreate(
                                    id,
                                    Component.literal("More: " + fileName),
                                    false,
                                    name -> new FilePackResources(name, path.toFile(), false),
                                    PackType.CLIENT_RESOURCES,
                                    Pack.Position.TOP,
                                    PackSource.DEFAULT
                            );
                            if (pack != null) {
                                consumer.accept(pack);
                            }
                        });
            } catch (IOException e) {
                System.err.println("[MoreFolders] Error scanning resourcepacks: " + e.getMessage());
            }
        });
    }

    private boolean isValidResourcePack(Path path) {
        try (FileSystem zipFs = FileSystems.newFileSystem(path, (ClassLoader) null)) {
            return Files.exists(zipFs.getPath("/assets"));
        } catch (IOException e) {
            return false;
        }
    }
}
