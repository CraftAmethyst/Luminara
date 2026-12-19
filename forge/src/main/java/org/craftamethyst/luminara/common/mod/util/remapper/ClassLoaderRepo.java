package org.craftamethyst.luminara.common.mod.util.remapper;

import io.izzel.arclight.api.PluginPatcher;
import io.izzel.arclight.api.Unsafe;

import net.md_5.specialsource.repo.ClassRepo;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;

import java.io.InputStream;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodType;
import java.net.URL;
import java.net.URLClassLoader;
import java.net.URLConnection;

public class ClassLoaderRepo implements ClassRepo, PluginPatcher.ClassRepo {

    private static final MethodHandle H_FIND_RESOURCE;

    static {
        try {
            H_FIND_RESOURCE =
                    Unsafe.lookup()
                            .findVirtual(
                                    ClassLoader.class,
                                    "findResource",
                                    MethodType.methodType(URL.class, String.class));
        } catch (NoSuchMethodException | IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    private final ClassLoader classLoader;

    public ClassLoaderRepo(ClassLoader classLoader) {
        this.classLoader = classLoader;
    }

    @Override
    public ClassNode findClass(String internalName) {
        return findClass(internalName, ClassReader.SKIP_CODE);
    }

    @Override
    public ClassNode findClass(String internalName, int parsingOptions) {
        try {
            String resourceName = internalName + ".class";
            URL url =
                    classLoader instanceof URLClassLoader
                            ? ((URLClassLoader) classLoader)
                                    .findResource(resourceName) // search local
                            : (URL) H_FIND_RESOURCE.invokeExact(classLoader, resourceName);
            if (url == null) {
                ClassLoader parent = classLoader.getParent();
                url =
                        parent == null
                                ? ClassLoader.getSystemResource(resourceName)
                                : parent.getResource(resourceName);
            }
            if (url == null) return null;
            URLConnection connection = url.openConnection();
            try (InputStream inputStream = connection.getInputStream()) {
                ClassReader reader = new ClassReader(inputStream);
                ClassNode classNode = new ClassNode();
                reader.accept(classNode, parsingOptions);
                return classNode;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }
}
