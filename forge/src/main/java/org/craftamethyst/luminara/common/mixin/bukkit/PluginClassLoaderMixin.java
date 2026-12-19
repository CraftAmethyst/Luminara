package org.craftamethyst.luminara.common.mixin.bukkit;

import io.izzel.tools.product.Product2;

import org.bukkit.UnsafeValues;
import org.bukkit.plugin.PluginDescriptionFile;
import org.bukkit.plugin.java.PluginClassLoader;
import org.craftamethyst.luminara.common.mod.util.remapper.ArclightRemapConfig;
import org.craftamethyst.luminara.common.mod.util.remapper.ArclightRemapper;
import org.craftamethyst.luminara.common.mod.util.remapper.ClassLoaderRemapper;
import org.craftamethyst.luminara.common.mod.util.remapper.RemappingClassLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.net.URLConnection;
import java.security.CodeSource;

@Mixin(value = PluginClassLoader.class, remap = false)
public abstract class PluginClassLoaderMixin extends URLClassLoader
        implements RemappingClassLoader {

    @Unique private ClassLoaderRemapper remapper;

    protected PluginClassLoaderMixin() {
        super(new URL[0]);
    }

    @Override
    public ClassLoaderRemapper getRemapper() {
        if (remapper == null) {
            remapper = ArclightRemapper.createClassLoaderRemapper(this);
        }
        return remapper;
    }

    @Override
    public ArclightRemapConfig getRemapConfig() {
        return ArclightRemapConfig.PLUGIN;
    }

    @Redirect(
            method = "findClass",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ljava/net/URLClassLoader;findClass(Ljava/lang/String;)Ljava/lang/Class;"))
    private Class<?> arclight$remapFallbackClass(URLClassLoader loader, String name)
            throws ClassNotFoundException {
        String path = name.replace('.', '/') + ".class";
        URL resource = ((PluginClassLoaderMixin) (Object) loader).findResource(path);
        if (resource == null) {
            throw new ClassNotFoundException(
                    name, new IOException("Missing class resource " + path));
        }

        URLConnection connection;
        try {
            connection = resource.openConnection();
            connection.connect();
        } catch (IOException exception) {
            throw new ClassNotFoundException(name, exception);
        }

        try {
            Product2<byte[], CodeSource> remapped =
                    ((RemappingClassLoader) (Object) loader)
                            .getRemapper()
                            .remapClass(
                                    name,
                                    () -> {
                                        try (InputStream input = connection.getInputStream()) {
                                            return input.readAllBytes();
                                        }
                                    },
                                    connection,
                                    ArclightRemapConfig.PLUGIN);
            return ((PluginClassLoaderMixin) (Object) loader)
                    .defineClass(name, remapped._1, 0, remapped._1.length, remapped._2);
        } catch (RuntimeException | LinkageError failure) {
            throw new ClassNotFoundException(name, failure);
        }
    }

    @Redirect(
            method = "findClass",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lorg/bukkit/UnsafeValues;processClass(Lorg/bukkit/plugin/PluginDescriptionFile;Ljava/lang/String;[B)[B"))
    private byte[] arclight$fixSwitchTable(
            UnsafeValues unsafe, PluginDescriptionFile description, String path, byte[] bytes)
            throws ClassNotFoundException {
        String className = path.substring(0, path.length() - ".class".length()).replace('/', '.');
        try {
            return unsafe.processClass(
                    description, path, ArclightRemapper.SWITCH_TABLE_FIXER.apply(bytes));
        } catch (RuntimeException | LinkageError failure) {
            throw new ClassNotFoundException(className, failure);
        }
    }

    @Redirect(
            method = "findClass",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lorg/bukkit/plugin/java/PluginClassLoader;defineClass(Ljava/lang/String;[BIILjava/security/CodeSource;)Ljava/lang/Class;"))
    private Class<?> arclight$remapClass(
            PluginClassLoader loader,
            String name,
            byte[] bytes,
            int offset,
            int length,
            CodeSource ignoredCodeSource)
            throws ClassNotFoundException {
        String path = name.replace('.', '/') + ".class";
        URL resource = ((PluginClassLoaderMixin) (Object) loader).findResource(path);
        if (resource == null) {
            throw new ClassNotFoundException(
                    name, new IOException("Missing class resource " + path));
        }

        URLConnection connection;
        try {
            connection = resource.openConnection();
            connection.connect();
        } catch (IOException exception) {
            throw new ClassNotFoundException(name, exception);
        }

        try {
            Product2<byte[], CodeSource> remapped =
                    ((RemappingClassLoader) (Object) loader)
                            .getRemapper()
                            .remapClass(name, () -> bytes, connection, ArclightRemapConfig.PLUGIN);
            return ((PluginClassLoaderMixin) (Object) loader)
                    .defineClass(name, remapped._1, 0, remapped._1.length, remapped._2);
        } catch (RuntimeException | LinkageError failure) {
            throw new ClassNotFoundException(name, failure);
        }
    }
}
