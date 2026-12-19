package fixture.probe;

import io.papermc.paper.plugin.loader.PluginClasspathBuilder;
import io.papermc.paper.plugin.loader.PluginLoader;
import io.papermc.paper.plugin.loader.library.impl.JarLibrary;
import io.papermc.paper.plugin.loader.library.impl.MavenLibraryResolver;

import org.eclipse.aether.artifact.DefaultArtifact;
import org.eclipse.aether.graph.Dependency;
import org.eclipse.aether.repository.RemoteRepository;

import java.nio.file.Path;

public final class Loader implements PluginLoader {
    @Override
    public void classloader(PluginClasspathBuilder classpathBuilder) {
        StartupLog.record("classloader");
        System.out.println("PAPER_PROBE PaperProbe classloader");
        classpathBuilder.addLibrary(new JarLibrary(Path.of("lib/probe-lib.jar")));
        MavenLibraryResolver resolver = new MavenLibraryResolver();
        resolver.addDependency(
                new Dependency(new DefaultArtifact("org.apache.commons:commons-csv:1.10.0"), null));
        resolver.addRepository(
                new RemoteRepository.Builder(
                                "central", "default", "https://repo.maven.apache.org/maven2/")
                        .build());
        classpathBuilder.addLibrary(resolver);
    }
}
