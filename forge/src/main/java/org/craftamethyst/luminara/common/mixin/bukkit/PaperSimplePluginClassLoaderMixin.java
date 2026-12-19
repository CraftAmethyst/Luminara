package org.craftamethyst.luminara.common.mixin.bukkit;

import io.izzel.tools.product.Product2;
import io.papermc.paper.plugin.configuration.PluginMeta;
import io.papermc.paper.plugin.entrypoint.classloader.ClassloaderBytecodeModifier;
import io.papermc.paper.plugin.entrypoint.classloader.PaperSimplePluginClassLoader;

import org.craftamethyst.luminara.common.mod.util.remapper.ArclightRemapConfig;
import org.craftamethyst.luminara.common.mod.util.remapper.ArclightRemapper;
import org.craftamethyst.luminara.common.mod.util.remapper.ClassLoaderRemapper;
import org.craftamethyst.luminara.common.mod.util.remapper.RemappingClassLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.net.URLConnection;
import java.security.CodeSource;

@Mixin(value = PaperSimplePluginClassLoader.class, remap = false)
public abstract class PaperSimplePluginClassLoaderMixin extends URLClassLoader
        implements RemappingClassLoader {
    @Unique private ClassLoaderRemapper luminara$remapper;

    protected PaperSimplePluginClassLoaderMixin() {
        super(new URL[0]);
    }

    @Override
    public ClassLoaderRemapper getRemapper() {
        if (luminara$remapper == null) {
            luminara$remapper = ArclightRemapper.createClassLoaderRemapper(this);
        }
        return luminara$remapper;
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
                                    "Lio/papermc/paper/plugin/entrypoint/classloader/ClassloaderBytecodeModifier;modify(Lio/papermc/paper/plugin/configuration/PluginMeta;[B)[B"))
    private byte[] luminara$fixPaperSwitchTable(
            ClassloaderBytecodeModifier modifier, PluginMeta configuration, byte[] classBytes)
            throws ClassNotFoundException {
        try {
            return modifier.modify(
                    configuration, ArclightRemapper.SWITCH_TABLE_FIXER.apply(classBytes));
        } catch (RuntimeException | LinkageError failure) {
            throw new ClassNotFoundException(
                    "Failed to transform Paper plugin " + configuration.getName() + " class",
                    failure);
        }
    }

    @Redirect(
            method = "findClass",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lio/papermc/paper/plugin/entrypoint/classloader/PaperSimplePluginClassLoader;defineClass(Ljava/lang/String;[BIILjava/security/CodeSource;)Ljava/lang/Class;"))
    private Class<?> luminara$remapPaperClass(
            PaperSimplePluginClassLoader loader,
            String name,
            byte[] bytes,
            int offset,
            int length,
            CodeSource ignored)
            throws ClassNotFoundException {
        String path = name.replace('.', '/') + ".class";
        URL resource = ((PaperSimplePluginClassLoaderMixin) (Object) loader).findResource(path);
        if (resource == null) {
            throw new ClassNotFoundException(
                    name, new IOException("Missing class resource " + path));
        }

        URLConnection connection;
        try {
            connection = resource.openConnection();
            connection.connect();
        } catch (IOException failure) {
            throw new ClassNotFoundException(name, failure);
        }

        try {
            Product2<byte[], CodeSource> remapped =
                    ((RemappingClassLoader) (Object) loader)
                            .getRemapper()
                            .remapClass(name, () -> bytes, connection, ArclightRemapConfig.PLUGIN);
            return ((PaperSimplePluginClassLoaderMixin) (Object) loader)
                    .defineClass(name, remapped._1, 0, remapped._1.length, remapped._2);
        } catch (RuntimeException | LinkageError failure) {
            throw new ClassNotFoundException(name, failure);
        }
    }
}
