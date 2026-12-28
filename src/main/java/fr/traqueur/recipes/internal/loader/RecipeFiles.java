package fr.traqueur.recipes.internal.loader;

import org.bukkit.plugin.Plugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.CodeSource;
import java.util.Comparator;
import java.util.List;
import java.util.jar.JarFile;
import java.util.stream.Stream;

/**
 * Finds the recipe files of a plugin, and copies the ones of its jar the first time.
 */
public final class RecipeFiles {

    private final Plugin plugin;

    public RecipeFiles(Plugin plugin) {
        this.plugin = plugin;
    }

    /**
     * @return the files of the folder and its subfolders, always in the same order
     */
    public List<Path> folder(String path) throws IOException {
        Path folder = resolve(path);
        if (Files.notExists(folder)) {
            Files.createDirectories(folder);
            copyDefaults(path);
        }
        if (!Files.isDirectory(folder)) {
            throw new IOException("is not a folder");
        }
        try (Stream<Path> files = Files.walk(folder)) {
            return files.filter(Files::isRegularFile)
                    .filter(file -> isRecipe(file.toString()))
                    .sorted(Comparator.comparing(file -> folder.relativize(file).toString().replace(File.separatorChar, '/')))
                    .toList();
        }
    }

    public Path file(String path) throws IOException {
        Path file = resolve(path);
        if (Files.notExists(file)) {
            copy(path.replace(File.separatorChar, '/'), file);
        }
        if (!Files.isRegularFile(file)) {
            throw new IOException("does not exist");
        }
        return file;
    }

    /** The path from the folder of the plugin, to show it. */
    public String name(Path file) {
        Path root = plugin.getDataFolder().toPath().toAbsolutePath().normalize();
        return (file.startsWith(root) ? root.relativize(file) : file).toString().replace(File.separatorChar, '/');
    }

    static boolean isRecipe(String file) {
        return file.endsWith(".yml") || file.endsWith(".yaml");
    }

    private Path resolve(String path) {
        return plugin.getDataFolder().toPath().resolve(path).toAbsolutePath().normalize();
    }

    private void copyDefaults(String path) throws IOException {
        CodeSource source = plugin.getClass().getProtectionDomain().getCodeSource();
        if (source == null || source.getLocation() == null) {
            return;
        }
        File jar;
        try {
            jar = new File(source.getLocation().toURI());
        } catch (URISyntaxException | IllegalArgumentException e) {
            return;
        }
        if (!jar.isFile()) {
            return;
        }
        String prefix = path.replace(File.separatorChar, '/').replaceAll("/+$", "") + "/";
        List<String> names;
        try (JarFile content = new JarFile(jar)) {
            names = content.stream().map(entry -> entry.getName())
                    .filter(name -> name.startsWith(prefix) && isRecipe(name)).toList();
        }
        for (String name : names) {
            copy(name, resolve(name));
        }
    }

    private void copy(String resource, Path target) throws IOException {
        try (InputStream content = plugin.getResource(resource)) {
            if (content != null && Files.notExists(target)) {
                Files.createDirectories(target.getParent());
                Files.copy(content, target);
            }
        }
    }
}
