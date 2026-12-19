package org.craftamethyst.luminara.build

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.provider.ListProperty
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

import java.util.zip.ZipFile
import org.objectweb.asm.ClassReader
import org.objectweb.asm.Opcodes
import org.objectweb.asm.tree.ClassNode
import java.io.InputStream
import java.util.zip.ZipEntry

abstract class VerifyPaperApi extends DefaultTask {
    @InputFiles
    @PathSensitive(PathSensitivity.RELATIVE)
    abstract ConfigurableFileCollection getClassDirectories()

    @InputFiles
    @PathSensitive(PathSensitivity.NONE)
    abstract ConfigurableFileCollection getApiArtifacts()

    @InputFiles
    @PathSensitive(PathSensitivity.NONE)
    abstract ConfigurableFileCollection getPackagedInputJars()

    @Input
    abstract ListProperty<String> getRequiredEntries()

    @Optional
    @InputFiles
    @PathSensitive(PathSensitivity.NONE)
    abstract ConfigurableFileCollection getPackagedJarFiles()

    @TaskAction
    void verifyApiPackage() {
        File jar = packagedJarFiles.singleFile
        if (!jar.isFile()) throw new GradleException("Missing loader JAR: ${jar}")

        Map<String, List<String>> officialClassSources = [:].withDefault { [] }
        apiArtifacts.files.findAll { VerifyPaperApi.isJar(it) && !it.name.contains('-sources') &&
                (it.name.startsWith('paper-api-') || it.name.startsWith('paper-mojangapi-')) }.each { File api ->
            new ZipFile(api).withCloseable { ZipFile zip ->
                zip.entries().each { ZipEntry entry ->
                    if (!VerifyPaperApi.isClassEntry(entry) || VerifyPaperApi.isMultiReleaseEntry(entry.name)) return
                    String className = VerifyPaperApi.readClassName(zip.getInputStream(entry), "${api.name}!${entry.name}")
                    VerifyPaperApi.validateClassPath(entry.name, className, "${api.name}!${entry.name}")
                    officialClassSources[className] << api.name
                }
            }
        }
        Set<String> officialApiClasses = officialClassSources.keySet()
        if (officialApiClasses.isEmpty()) throw new GradleException('Pinned Paper API classes were not supplied')
        List<String> duplicateOfficialClasses = officialClassSources.findAll { name, sources -> sources.size() > 1 }.keySet().sort()
        if (!duplicateOfficialClasses.isEmpty()) throw new GradleException("Paper API classes have multiple official sources: ${duplicateOfficialClasses}")

        Map<String, List<String>> packagedApiSources = [:].withDefault { [] }
        packagedInputJars.files.findAll { VerifyPaperApi.isJar(it) }.each { File inputJar ->
            new ZipFile(inputJar).withCloseable { ZipFile zip ->
                zip.entries().each { ZipEntry entry ->
                    if (!VerifyPaperApi.isClassEntry(entry) || VerifyPaperApi.isMultiReleaseEntry(entry.name) || !officialApiClasses.contains(VerifyPaperApi.classPath(entry.name))) return
                    String className = VerifyPaperApi.readClassName(zip.getInputStream(entry), "${inputJar.name}!${entry.name}")
                    VerifyPaperApi.validateClassPath(entry.name, className, "${inputJar.name}!${entry.name}")
                    packagedApiSources[className] << "${inputJar.name}!${entry.name}"
                }
            }
        }
        List<String> invalidPackagedSources = officialApiClasses.findAll { String name -> packagedApiSources[name].size() != 1 }.sort()
        if (!invalidPackagedSources.isEmpty()) {
            Map<String, List<String>> details = invalidPackagedSources.collectEntries { String name -> [(name): packagedApiSources[name]] }
            throw new GradleException("Paper API packaging inputs must contain each official class exactly once: ${details}")
        }

        Map<String, List<String>> sourceClasses = [:].withDefault { [] }
        classDirectories.files.findAll { it.exists() }.each { File root ->
            if (root.isDirectory()) project.fileTree(root).matching { include '**/*.class' }.files.each { File sourceClass ->
                String path = root.toPath().relativize(sourceClass.toPath()).toString().replace('\\', '/')
                String className = sourceClass.withInputStream { InputStream stream -> VerifyPaperApi.readClassName(stream, sourceClass.toString()) }
                VerifyPaperApi.validateClassPath(path, className, sourceClass.toString())
                sourceClasses[className] << root.toString()
            }
        }
        List<String> duplicateCompiledClasses = sourceClasses.findAll { name, roots -> roots.size() > 1 }.keySet().sort()
        if (!duplicateCompiledClasses.isEmpty()) throw new GradleException("Classes have multiple compiled sources: ${duplicateCompiledClasses}")
        List<String> localApiClasses = sourceClasses.keySet().findAll { officialApiClasses.contains(it) }.sort()
        if (!localApiClasses.isEmpty()) throw new GradleException("Official Paper API classes are also compiled locally: ${localApiClasses}")

        Map<String, Integer> entryCounts = [:].withDefault { 0 }
        Set<String> allFinalClassNames = [] as Set
        Map<String, List<String>> finalClasses = [:].withDefault { [] }
        Map<String, String> classEntries = [:]
        new ZipFile(jar).withCloseable { ZipFile zip ->
            zip.entries().each { ZipEntry entry ->
                if (entry.directory) return
                entryCounts[entry.name]++
                if (!VerifyPaperApi.isClassEntry(entry)) return
                String className = VerifyPaperApi.readClassName(zip.getInputStream(entry), "${jar.name}!${entry.name}")
                VerifyPaperApi.validateClassPath(entry.name, className, "${jar.name}!${entry.name}")
                allFinalClassNames.add(className)
                if (!VerifyPaperApi.isMultiReleaseEntry(entry.name)) {
                    finalClasses[className] << entry.name
                    classEntries[className] = entry.name
                }
            }
        }

        List<String> duplicateEntries = entryCounts.findAll { name, count -> count > 1 }.keySet().sort()
        if (!duplicateEntries.isEmpty()) throw new GradleException("Duplicate entries in ${jar.name}: ${duplicateEntries}")
        List<String> duplicateClasses = finalClasses.findAll { name, entries -> entries.size() > 1 }.keySet().sort()
        if (!duplicateClasses.isEmpty()) throw new GradleException("Duplicate binary classes in ${jar.name}: ${duplicateClasses}")
        List<String> missingApiClasses = officialApiClasses.findAll { !finalClasses.containsKey(it) }.sort()
        if (!missingApiClasses.isEmpty()) throw new GradleException("Missing official Paper API classes in ${jar.name}: ${missingApiClasses}")

        List<String> forbidden = allFinalClassNames.findAll { String name ->
            name.startsWith('net/minecraft/') ||
                    name.startsWith('com/mojang/') ||
                    name.startsWith('com/google/common/') ||
                    name.startsWith('com/google/gson/') ||
                    name.startsWith('it/unimi/dsi/fastutil/') ||
                    name.startsWith('org/joml/') ||
                    name.startsWith('org/objectweb/asm/') ||
                    name.startsWith('org/slf4j/') ||
                    name.startsWith('org/apache/logging/') ||
                    ((name.startsWith('org/bukkit/') || name.startsWith('io/papermc/paper/')) &&
                            !officialApiClasses.contains(name) && !sourceClasses.containsKey(name))
        }.sort()
        if (!forbidden.isEmpty()) throw new GradleException("Unexpected server/API classes in ${jar.name}: ${forbidden}")

        List<String> missingResources = requiredEntries.get().findAll { !entryCounts.containsKey(it) }
        if (!missingResources.isEmpty()) throw new GradleException("Missing Paper runtime resources in ${jar.name}: ${missingResources}")
        verifyServiceProviders(jar, classEntries, requiredEntries.get().findAll { it.startsWith('META-INF/services/') })
    }

    private static void verifyServiceProviders(File jar, Map<String, String> classEntries, List<String> services) {
        new ZipFile(jar).withCloseable { ZipFile zip ->
            services.each { String servicePath ->
                List<String> providers = zip.getInputStream(zip.getEntry(servicePath)).withCloseable { InputStream stream ->
                    stream.getText('UTF-8').readLines().collect { String line ->
                        int comment = line.indexOf('#')
                        (comment < 0 ? line : line.substring(0, comment)).trim()
                    }.findAll { it }
                }
                if (providers.size() != 1) throw new GradleException("Expected one provider in ${jar.name}!${servicePath}, found ${providers}")

                String serviceName = servicePath.substring('META-INF/services/'.length()).replace('.', '/')
                String providerName = providers.get(0).replace('.', '/')
                if (!classEntries.containsKey(serviceName)) throw new GradleException("Missing service interface ${serviceName} in ${jar.name}")
                if (!classEntries.containsKey(providerName)) throw new GradleException("Missing service provider ${providerName} in ${jar.name}")

                ClassNode service = VerifyPaperApi.readClassNode(zip, zip.getEntry(classEntries[serviceName]), "${jar.name}!${serviceName}")
                ClassNode provider = VerifyPaperApi.readClassNode(zip, zip.getEntry(classEntries[providerName]), "${jar.name}!${providerName}")
                if ((service.access & Opcodes.ACC_INTERFACE) == 0) throw new GradleException("Service type is not an interface: ${serviceName}")
                if (!(provider.access & Opcodes.ACC_PUBLIC) || (provider.access & (Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT))) {
                    throw new GradleException("Service provider is not a public concrete class: ${providerName}")
                }
                if (!provider.interfaces.contains(serviceName)) throw new GradleException("Service provider ${providerName} does not implement ${serviceName}")
                boolean publicNoArgConstructor = provider.methods.any { method ->
                    method.name == '<init>' && method.desc == '()V' && (method.access & Opcodes.ACC_PUBLIC)
                }
                if (!publicNoArgConstructor) throw new GradleException("Service provider has no public no-argument constructor: ${providerName}")
            }
        }
    }

    private static ClassNode readClassNode(ZipFile zip, ZipEntry entry, String source) {
        ClassNode node = new ClassNode(Opcodes.ASM9)
        try {
            zip.getInputStream(entry).withCloseable { InputStream stream ->
                new ClassReader(stream).accept(node, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES)
            }
        } catch (Exception failure) {
            throw new GradleException("Cannot read service class ${source}: ${failure.message}", failure)
        }
        node
    }

    private static String readClassName(InputStream stream, String source) {
        try {
            new ClassReader(stream).className
        } catch (Exception failure) {
            throw new GradleException("Cannot read class ${source}: ${failure.message}", failure)
        } finally {
            stream.close()
        }
    }

    private static void validateClassPath(String entryName, String className, String source) {
        String expected = VerifyPaperApi.classPath(entryName)
        if (expected != className) throw new GradleException("Class path/name mismatch in ${source}: expected ${expected}, found ${className}")
    }

    private static String classPath(String entryName) {
        String path = entryName.replaceFirst('^META-INF/versions/[0-9]+/', '')
        path.endsWith('.class') ? path.substring(0, path.length() - '.class'.length()) : path
    }

    private static boolean isClassEntry(ZipEntry entry) {
        entry.name.endsWith('.class') && !entry.name.endsWith('/module-info.class') && entry.name != 'module-info.class'
    }

    private static boolean isMultiReleaseEntry(String entryName) {
        entryName.startsWith('META-INF/versions/')
    }

    private static boolean isJar(File file) {
        file.isFile() && file.name.endsWith('.jar')
    }
}
