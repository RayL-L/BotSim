package org.darbots.sim.runtime;

import javax.tools.*;
import java.io.Closeable;
import java.io.File;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;

/**
 * Hot-compiles an external standard FTC TeamCode Java source directory in place using the JDK's
 * {@link JavaCompiler} and loads the compiled classes into an isolated child-first
 * {@link URLClassLoader}.
 *
 * This lets users edit their real robot TeamCode files and immediately reload & run changes in the
 * simulator without modifying simulator code or restarting the JVM.
 */
public class TeamCodeCompiler {

    public static final class CompileResult implements Closeable {
        public final boolean success;
        public final Path sourceDir;
        public final Path classesDir;
        public final URLClassLoader classLoader;
        public final List<String> diagnostics;
        public final int compiledFileCount;

        public CompileResult(boolean success, Path sourceDir, Path classesDir,
                             URLClassLoader classLoader, List<String> diagnostics, int compiledFileCount) {
            this.success = success;
            this.sourceDir = sourceDir;
            this.classesDir = classesDir;
            this.classLoader = classLoader;
            this.diagnostics = Collections.unmodifiableList(diagnostics);
            this.compiledFileCount = compiledFileCount;
        }

        public String formattedDiagnostics() {
            if (diagnostics.isEmpty()) return "";
            StringBuilder sb = new StringBuilder();
            for (String d : diagnostics) {
                sb.append(d).append('\n');
            }
            return sb.toString();
        }

        @Override
        public void close() {
            if (classLoader != null) {
                try {
                    classLoader.close();
                } catch (IOException ignored) {
                }
            }
            if (classesDir != null) {
                deleteRecursively(classesDir);
            }
        }
    }

    /**
     * Child-first ClassLoader for {@code org.firstinspires.ftc.teamcode.*} so freshly compiled
     * TeamCode edits always take precedence over any precompiled classes on the parent classpath.
     */
    private static final class TeamCodeClassLoader extends URLClassLoader {
        TeamCodeClassLoader(URL[] urls, ClassLoader parent) {
            super(urls, parent);
        }

        @Override
        protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            synchronized (getClassLoadingLock(name)) {
                Class<?> loaded = findLoadedClass(name);
                if (loaded != null) {
                    if (resolve) resolveClass(loaded);
                    return loaded;
                }
                if (name.startsWith("org.firstinspires.ftc.teamcode.")) {
                    try {
                        Class<?> c = findClass(name);
                        if (resolve) resolveClass(c);
                        return c;
                    } catch (ClassNotFoundException ignored) {
                        // Fall back to parent if not in this compilation unit
                    }
                }
                return super.loadClass(name, resolve);
            }
        }
    }

    public CompileResult compileAndLoad(Path sourceDir, ClassLoader parentLoader) {
        if (sourceDir == null || !Files.isDirectory(sourceDir)) {
            return new CompileResult(false, sourceDir, null, null,
                    List.of("TeamCode directory does not exist: " + sourceDir), 0);
        }

        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            return new CompileResult(false, sourceDir, null, null,
                    List.of("No JDK JavaCompiler available (run the simulator with a JDK 17+, not a JRE)."), 0);
        }

        List<File> javaFiles = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(sourceDir)) {
            walk.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().endsWith(".java"))
                    .sorted()
                    .forEach(p -> javaFiles.add(p.toFile()));
        } catch (IOException e) {
            return new CompileResult(false, sourceDir, null, null,
                    List.of("Failed scanning TeamCode directory: " + e.getMessage()), 0);
        }

        if (javaFiles.isEmpty()) {
            return new CompileResult(false, sourceDir, null, null,
                    List.of("No .java files found under " + sourceDir), 0);
        }

        Path outDir;
        try {
            outDir = Files.createTempDirectory("ftc-sim-teamcode-");
        } catch (IOException e) {
            return new CompileResult(false, sourceDir, null, null,
                    List.of("Failed creating temp classes directory: " + e.getMessage()), 0);
        }

        DiagnosticCollector<JavaFileObject> collector = new DiagnosticCollector<>();
        List<String> messages = new ArrayList<>();

        boolean ok;
        try (StandardJavaFileManager fileManager = compiler.getStandardFileManager(
                collector, Locale.ROOT, StandardCharsets.UTF_8)) {

            Iterable<? extends JavaFileObject> units = fileManager.getJavaFileObjectsFromFiles(javaFiles);

            // Build compile classpath excluding precompiled teamcode-bridge classes so javac
            // always compiles strictly against the live source files + ftc-sdk-sim runtime.
            String filteredClasspath = buildFilteredClasspath();
            List<String> options = Arrays.asList(
                    "-d", outDir.toAbsolutePath().toString(),
                    "-classpath", filteredClasspath,
                    "-encoding", "UTF-8",
                    "-g",
                    "-nowarn"
            );

            JavaCompiler.CompilationTask task = compiler.getTask(
                    null, fileManager, collector, options, null, units);
            ok = Boolean.TRUE.equals(task.call());
        } catch (IOException e) {
            deleteRecursively(outDir);
            return new CompileResult(false, sourceDir, null, null,
                    List.of("Compiler I/O error: " + e.getMessage()), javaFiles.size());
        }

        for (Diagnostic<? extends JavaFileObject> d : collector.getDiagnostics()) {
            if (d.getKind() == Diagnostic.Kind.ERROR || !ok) {
                String src = d.getSource() != null ? d.getSource().getName() : "<unknown>";
                messages.add(String.format("[%s] %s:%d: %s",
                        d.getKind(), src, d.getLineNumber(), d.getMessage(Locale.ROOT)));
            }
        }

        if (!ok) {
            deleteRecursively(outDir);
            return new CompileResult(false, sourceDir, null, null, messages, javaFiles.size());
        }

        try {
            URLClassLoader cl = new TeamCodeClassLoader(
                    new URL[]{outDir.toUri().toURL()}, parentLoader);
            return new CompileResult(true, sourceDir, outDir, cl, messages, javaFiles.size());
        } catch (MalformedURLException e) {
            deleteRecursively(outDir);
            return new CompileResult(false, sourceDir, null, null,
                    List.of("Invalid output URL: " + e.getMessage()), javaFiles.size());
        }
    }

    private static String buildFilteredClasspath() {
        String raw = System.getProperty("java.class.path", "");
        String sep = File.pathSeparator;
        String[] entries = raw.split(java.util.regex.Pattern.quote(sep));
        StringBuilder sb = new StringBuilder();
        for (String entry : entries) {
            if (entry.isEmpty()) continue;
            // Exclude precompiled teamcode-bridge output so renamed/deleted TeamCode classes
            // cannot silently leak from an older Gradle build during hot-reload.
            String normalized = entry.replace('\\', '/');
            if (normalized.contains("/teamcode-bridge/")) {
                continue;
            }
            if (sb.length() > 0) sb.append(sep);
            sb.append(entry);
        }
        return sb.toString();
    }

    private static void deleteRecursively(Path dir) {
        if (dir == null || !Files.exists(dir)) return;
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (IOException ignored) {
                }
            });
        } catch (IOException ignored) {
        }
    }
}
