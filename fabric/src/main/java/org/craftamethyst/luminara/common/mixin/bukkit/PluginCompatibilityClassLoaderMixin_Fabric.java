package org.craftamethyst.luminara.common.mixin.bukkit;

import org.bukkit.plugin.java.PluginClassLoader;
import org.craftamethyst.luminara.fabric.compat.PluginRuntimePatches;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.net.URLConnection;
import java.security.CodeSigner;
import java.security.CodeSource;

@Mixin(value = PluginClassLoader.class, remap = false)
public abstract class PluginCompatibilityClassLoaderMixin_Fabric extends URLClassLoader {

    protected PluginCompatibilityClassLoaderMixin_Fabric() {
        super(new URL[0]);
    }

    @Redirect(
            method = "findClass",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ljava/net/URLClassLoader;findClass(Ljava/lang/String;)Ljava/lang/Class;"))
    private Class<?> luminara$patchFallbackClass(URLClassLoader loader, String name)
            throws ClassNotFoundException {
        String path = name.replace('.', '/') + ".class";
        URL resource = loader.findResource(path);
        if (resource == null) {
            throw new ClassNotFoundException(name);
        }

        byte[] classBytes;
        try {
            URLConnection connection = resource.openConnection();
            try (InputStream input = connection.getInputStream()) {
                classBytes = input.readAllBytes();
            }
        } catch (IOException exception) {
            throw new ClassNotFoundException(name, exception);
        }

        byte[] transformed = PluginRuntimePatches.transform(name, classBytes, 0, classBytes.length);
        CodeSource codeSource = new CodeSource(resource, (CodeSigner[]) null);
        return ((PluginCompatibilityClassLoaderMixin_Fabric) (Object) loader)
                .defineClass(name, transformed, 0, transformed.length, codeSource);
    }

    @Redirect(
            method = "findClass",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lorg/bukkit/plugin/java/PluginClassLoader;defineClass(Ljava/lang/String;[BIILjava/security/CodeSource;)Ljava/lang/Class;"))
    private Class<?> luminara$patchPluginClass(
            PluginClassLoader loader,
            String name,
            byte[] bytes,
            int offset,
            int length,
            CodeSource codeSource)
            throws ClassNotFoundException {
        byte[] transformed = PluginRuntimePatches.transform(name, bytes, offset, length);
        return ((PluginCompatibilityClassLoaderMixin_Fabric) (Object) loader)
                .defineClass(name, transformed, 0, transformed.length, codeSource);
    }
}
