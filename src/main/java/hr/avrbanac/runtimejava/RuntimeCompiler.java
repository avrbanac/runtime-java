package hr.avrbanac.runtimejava;

import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.FileObject;
import javax.tools.ForwardingJavaFileManager;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;
import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.net.URI;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Compiles one or more Java sources (as text) together, in memory, and loads the result into a single
 * fresh {@link ClassLoader}. Sources in one batch can reference each other.
 *
 * <p>Requires a JDK at runtime, since it relies on {@link javax.tools.JavaCompiler}.</p>
 */
public class RuntimeCompiler {

    private static final Pattern CLASS_NAME = Pattern.compile("\\b(?:class|interface|enum|record)\\s+(\\w+)");

    /** Result of a compilation: the loader holding the new classes, and the top-level classes loaded. */
    public static final class CompiledUnit {
        private final ClassLoader classLoader;
        private final List<Class<?>> classes;

        CompiledUnit(ClassLoader classLoader, List<Class<?>> classes) {
            this.classLoader = classLoader;
            this.classes = classes;
        }

        public ClassLoader getClassLoader() {
            return classLoader;
        }

        /** Top-level classes (no synthetic/nested classes), in no particular order. */
        public List<Class<?>> getClasses() {
            return classes;
        }
    }

    public CompiledUnit compileAll(Collection<String> sources) {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            throw new IllegalStateException("No system Java compiler available - run on a JDK, not a JRE.");
        }

        List<JavaFileObject> sourceObjects = new ArrayList<>();
        for (String source : sources) {
            sourceObjects.add(new StringSource(extractClassName(source), source));
        }

        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        StandardJavaFileManager standard = compiler.getStandardFileManager(diagnostics, null, null);
        InMemoryFileManager fileManager = new InMemoryFileManager(standard);

        // Reuse the running application's classpath so sources can reference RuntimePlugin, Spring, etc.
        List<String> options = List.of("-classpath", System.getProperty("java.class.path"));

        boolean ok = compiler.getTask(null, fileManager, diagnostics, options, null, sourceObjects).call();
        if (!ok) {
            StringBuilder sb = new StringBuilder("Runtime compilation failed:");
            for (Diagnostic<? extends JavaFileObject> d : diagnostics.getDiagnostics()) {
                sb.append("\n  ").append(d);
            }
            throw new IllegalStateException(sb.toString());
        }

        Map<String, byte[]> bytecode = fileManager.bytecode();
        InMemoryClassLoader loader = new InMemoryClassLoader(bytecode, RuntimePlugin.class.getClassLoader());

        List<Class<?>> topLevel = new ArrayList<>();
        try {
            for (String name : bytecode.keySet()) {
                if (name.contains("$")) {
                    continue; // skip nested / synthetic classes; they load on demand via the loader
                }
                topLevel.add(loader.loadClass(name));
            }
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("Failed to load a compiled class", e);
        }
        return new CompiledUnit(loader, topLevel);
    }

    private static String extractClassName(String source) {
        Matcher m = CLASS_NAME.matcher(source);
        if (!m.find()) {
            throw new IllegalArgumentException("Could not find a type declaration in the supplied source");
        }
        return m.group(1);
    }

    /** Source provided as an in-memory string rather than a file on disk. */
    private static final class StringSource extends SimpleJavaFileObject {
        private final String code;

        StringSource(String className, String code) {
            super(URI.create("string:///" + className + Kind.SOURCE.extension), Kind.SOURCE);
            this.code = code;
        }

        @Override
        public CharSequence getCharContent(boolean ignoreEncodingErrors) {
            return code;
        }
    }

    /** Captures emitted bytecode in a byte array instead of writing a .class file. */
    private static final class InMemoryClassFile extends SimpleJavaFileObject {
        private final ByteArrayOutputStream bytes = new ByteArrayOutputStream();

        InMemoryClassFile(String className) {
            super(URI.create("mem:///" + className.replace('.', '/') + Kind.CLASS.extension), Kind.CLASS);
        }

        @Override
        public OutputStream openOutputStream() {
            return bytes;
        }

        byte[] toBytes() {
            return bytes.toByteArray();
        }
    }

    /** Routes compiler output to {@link InMemoryClassFile}s keyed by binary class name. */
    private static final class InMemoryFileManager extends ForwardingJavaFileManager<StandardJavaFileManager> {
        private final Map<String, InMemoryClassFile> outputs = new HashMap<>();

        InMemoryFileManager(StandardJavaFileManager delegate) {
            super(delegate);
        }

        @Override
        public JavaFileObject getJavaFileForOutput(Location location, String className, JavaFileObject.Kind kind, FileObject sibling) {
            InMemoryClassFile file = new InMemoryClassFile(className);
            outputs.put(className, file);
            return file;
        }

        Map<String, byte[]> bytecode() {
            Map<String, byte[]> result = new HashMap<>();
            outputs.forEach((name, file) -> result.put(name, file.toBytes()));
            return result;
        }
    }

    /** Defines classes from the in-memory bytecode map; delegates everything else to the parent. */
    private static final class InMemoryClassLoader extends ClassLoader {
        private final Map<String, byte[]> classes;

        InMemoryClassLoader(Map<String, byte[]> classes, ClassLoader parent) {
            super(parent);
            this.classes = classes;
        }

        @Override
        protected Class<?> findClass(String name) throws ClassNotFoundException {
            byte[] b = classes.get(name);
            if (b == null) {
                return super.findClass(name);
            }
            return defineClass(name, b, 0, b.length);
        }
    }
}
