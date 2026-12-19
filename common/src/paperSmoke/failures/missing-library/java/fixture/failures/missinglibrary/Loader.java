package fixture.failures.missinglibrary;

import io.papermc.paper.plugin.loader.PluginClasspathBuilder;
import io.papermc.paper.plugin.loader.PluginLoader;
import io.papermc.paper.plugin.loader.library.impl.JarLibrary;

import java.nio.file.Path;

public final class Loader implements PluginLoader {
    @Override
    public void classloader(PluginClasspathBuilder builder) {
        builder.addLibrary(new JarLibrary(Path.of("lib/absent-fixture.jar")));
    }
}
