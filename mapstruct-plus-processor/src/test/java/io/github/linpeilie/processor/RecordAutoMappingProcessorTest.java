package io.github.linpeilie.processor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.fail;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.annotation.processing.Processor;
import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.StandardLocation;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mapstruct.ap.MappingProcessor;

/**
 * Record mapping compilation tests for annotation propagation onto both the
 * generated field and accessor, including property names that start with
 * JavaBean accessor prefixes such as {@code set}, {@code is} and {@code get}.
 */
class RecordAutoMappingProcessorTest {

    @TempDir
    Path tempDir;

    @Test
    @DisplayName("record 字段名以 set/is 开头时，重命名映射只生成一次且保留完整属性名")
    void recordFieldsStartingWithSetOrIsKeepFullPropertyName() throws Exception {
        assumeRecordsSupported();

        CompilationResult result = compile("rename",
            mapperConfiguration("rename"),
            sourceFile("rename", "Source.java",
                "package rename;",
                "import io.github.linpeilie.annotations.AutoMapper;",
                "import io.github.linpeilie.annotations.AutoMapping;",
                "@AutoMapper(target = Target.class, reverseConvertGenerate = false)",
                "public record Source(",
                "    @AutoMapping(target = \"code\", targetClass = Target.class, reverseConvertGenerate = false)",
                "    String settlementCode,",
                "    @AutoMapping(target = \"isPublish\", targetClass = Target.class, reverseConvertGenerate = false)",
                "    Boolean issuerTag,",
                "    @AutoMapping(target = \"legalPerson\", targetClass = Target.class, reverseConvertGenerate = false)",
                "    Boolean corporationTag",
                ") {}",
                ""),
            sourceFile("rename", "Target.java",
                "package rename;",
                "import io.github.linpeilie.annotations.Immutable;",
                "@Immutable",
                "public record Target(String code, Boolean isPublish, Boolean legalPerson) {}",
                ""));

        assertCompilationSucceeded(result);
        String mapper = result.readGeneratedMapper("rename");
        assertThat(mapper).contains("source = \"settlementCode\"");
        assertThat(mapper).contains("source = \"issuerTag\"");
        assertThat(mapper).contains("source = \"corporationTag\"");
        assertThat(mapper).doesNotContain("source = \"tlementCode\"");
        assertThat(mapper).doesNotContain("source = \"suerTag\"");
        assertThat(countOccurrences(mapper, "target = \"code\"")).isEqualTo(1);
        assertThat(countOccurrences(mapper, "target = \"isPublish\"")).isEqualTo(1);
        assertThat(countOccurrences(mapper, "target = \"legalPerson\"")).isEqualTo(1);
    }

    @Test
    @DisplayName("record 字段使用 expression 重命名时，同一目标属性只生成一条映射")
    void recordExpressionMappingIsGeneratedOnce() throws Exception {
        assumeRecordsSupported();

        CompilationResult result = compile("expr",
            mapperConfiguration("expr"),
            sourceFile("expr", "Source.java",
                "package expr;",
                "import io.github.linpeilie.annotations.AutoMapper;",
                "import io.github.linpeilie.annotations.AutoMapping;",
                "@AutoMapper(target = Target.class, reverseConvertGenerate = false)",
                "public record Source(",
                "    @AutoMapping(target = \"code\", targetClass = Target.class, expression = \"java(source.settlementCode())\", reverseConvertGenerate = false)",
                "    String settlementCode,",
                "    @AutoMapping(target = \"isPublish\", targetClass = Target.class, expression = \"java(source.issuerTag())\", reverseConvertGenerate = false)",
                "    Boolean issuerTag",
                ") {}",
                ""),
            sourceFile("expr", "Target.java",
                "package expr;",
                "import io.github.linpeilie.annotations.Immutable;",
                "@Immutable",
                "public record Target(String code, Boolean isPublish) {}",
                ""));

        assertCompilationSucceeded(result);
        String mapper = result.readGeneratedMapper("expr");
        assertThat(countOccurrences(mapper, "expression = \"java(source.settlementCode())\"")).isEqualTo(1);
        assertThat(countOccurrences(mapper, "expression = \"java(source.issuerTag())\"")).isEqualTo(1);
        assertThat(mapper).doesNotContain("source = \"tlementCode\"");
        assertThat(mapper).doesNotContain("source = \"suerTag\"");
    }

    @Test
    @DisplayName("record 字段名以 get 开头或为 isEmpty 时，仍使用完整组件名")
    void recordFieldsStartingWithGetOrNamedIsEmptyKeepFullPropertyName() throws Exception {
        assumeRecordsSupported();

        CompilationResult result = compile("prefix",
            mapperConfiguration("prefix"),
            sourceFile("prefix", "Source.java",
                "package prefix;",
                "import io.github.linpeilie.annotations.AutoMapper;",
                "import io.github.linpeilie.annotations.AutoMapping;",
                "@AutoMapper(target = Target.class, reverseConvertGenerate = false)",
                "public record Source(",
                "    @AutoMapping(target = \"code\", targetClass = Target.class, reverseConvertGenerate = false)",
                "    String getterName,",
                "    @AutoMapping(target = \"empty\", targetClass = Target.class, reverseConvertGenerate = false)",
                "    Boolean isEmpty",
                ") {}",
                ""),
            sourceFile("prefix", "Target.java",
                "package prefix;",
                "import io.github.linpeilie.annotations.Immutable;",
                "@Immutable",
                "public record Target(String code, Boolean empty) {}",
                ""));

        assertCompilationSucceeded(result);
        String mapper = result.readGeneratedMapper("prefix");
        assertThat(mapper).contains("source = \"getterName\"");
        assertThat(mapper).contains("source = \"isEmpty\"");
        assertThat(mapper).doesNotContain("source = \"terName\"");
        assertThat(mapper).doesNotContain("source = \"empty\"");
        assertThat(countOccurrences(mapper, "target = \"code\"")).isEqualTo(1);
        assertThat(countOccurrences(mapper, "target = \"empty\"")).isEqualTo(1);
    }

    @Test
    @DisplayName("仅在重写的 record accessor 上标注 @AutoMapping 时，仍使用组件名")
    void annotatedRecordAccessorKeepsComponentName() throws Exception {
        assumeRecordsSupported();

        CompilationResult result = compile("accessor",
            mapperConfiguration("accessor"),
            sourceFile("accessor", "Source.java",
                "package accessor;",
                "import io.github.linpeilie.annotations.AutoMapper;",
                "import io.github.linpeilie.annotations.AutoMapping;",
                "@AutoMapper(target = Target.class, reverseConvertGenerate = false)",
                "public record Source(String settlementCode) {",
                "    @Override",
                "    @AutoMapping(target = \"code\", targetClass = Target.class, reverseConvertGenerate = false)",
                "    public String settlementCode() {",
                "        return settlementCode;",
                "    }",
                "}",
                ""),
            sourceFile("accessor", "Target.java",
                "package accessor;",
                "import io.github.linpeilie.annotations.Immutable;",
                "@Immutable",
                "public record Target(String code) {}",
                ""));

        assertCompilationSucceeded(result);
        String mapper = result.readGeneratedMapper("accessor");
        assertThat(mapper).contains("source = \"settlementCode\"");
        assertThat(mapper).doesNotContain("source = \"tlementCode\"");
        assertThat(countOccurrences(mapper, "target = \"code\"")).isEqualTo(1);
    }

    @Test
    @DisplayName("issue 172: record 上的 @AutoMapping expression 只生成一条目标属性映射")
    void issue172RecordAutoMappingExpressionIsDeduplicated() throws Exception {
        assumeRecordsSupported();

        CompilationResult result = compile("issue172",
            mapperConfiguration("issue172"),
            sourceFile("issue172", "SysTenantPackageAddBo.java",
                "package issue172;",
                "import io.github.linpeilie.annotations.AutoMapper;",
                "import io.github.linpeilie.annotations.AutoMapping;",
                "@AutoMapper(target = SysTenantPackage.class, reverseConvertGenerate = false)",
                "public record SysTenantPackageAddBo(",
                "    @AutoMapping(target = \"menuIds\", expression = \"java(String.join(\\\",\\\", source.menuIds()))\")",
                "    String[] menuIds",
                ") {}",
                ""),
            sourceFile("issue172", "SysTenantPackage.java",
                "package issue172;",
                "public class SysTenantPackage {",
                "    private String menuIds;",
                "    public String getMenuIds() { return menuIds; }",
                "    public void setMenuIds(String menuIds) { this.menuIds = menuIds; }",
                "}",
                ""));

        assertCompilationSucceeded(result);
        String mapper = result.readGeneratedMapper("issue172", "SysTenantPackageAddBoToSysTenantPackageMapper");
        assertThat(mapper).doesNotContain("mapped more than once");
        assertThat(countOccurrences(mapper, "target = \"menuIds\"")).isEqualTo(2);
        assertThat(countOccurrences(mapper,
            "expression = \"java(String.join(\\\",\\\", source.menuIds()))\"")).isEqualTo(2);
    }

    @Test
    @DisplayName("issue 172: record 上同名 @AutoMapping 重命名时只生成一条映射")
    void issue172RecordAutoMappingRenameIsDeduplicated() throws Exception {
        assumeRecordsSupported();

        CompilationResult result = compile("issue172rename",
            mapperConfiguration("issue172rename"),
            sourceFile("issue172rename", "RenameSource.java",
                "package issue172rename;",
                "import io.github.linpeilie.annotations.AutoMapper;",
                "import io.github.linpeilie.annotations.AutoMapping;",
                "@AutoMapper(target = RenameTarget.class, reverseConvertGenerate = false)",
                "public record RenameSource(",
                "    @AutoMapping(target = \"packageName\", targetClass = RenameTarget.class, reverseConvertGenerate = false)",
                "    String menuIds",
                ") {}",
                ""),
            sourceFile("issue172rename", "RenameTarget.java",
                "package issue172rename;",
                "public class RenameTarget {",
                "    private String packageName;",
                "    public String getPackageName() { return packageName; }",
                "    public void setPackageName(String packageName) { this.packageName = packageName; }",
                "}",
                ""));

        assertCompilationSucceeded(result);
        String mapper = result.readGeneratedMapper("issue172rename", "RenameSourceToRenameTargetMapper");
        assertThat(countOccurrences(mapper, "target = \"packageName\"")).isEqualTo(2);
        assertThat(countOccurrences(mapper, "source = \"menuIds\"")).isEqualTo(2);
    }

    @Test
    @DisplayName("issue 172: record 上的 @ReverseAutoMapping 只生成一条反向映射")
    void issue172RecordReverseAutoMappingIsDeduplicated() throws Exception {
        assumeRecordsSupported();

        CompilationResult result = compile("issue172reverse",
            mapperConfiguration("issue172reverse"),
            sourceFile("issue172reverse", "ReverseSource.java",
                "package issue172reverse;",
                "import io.github.linpeilie.annotations.AutoMapper;",
                "import io.github.linpeilie.annotations.Immutable;",
                "import io.github.linpeilie.annotations.ReverseAutoMapping;",
                "@AutoMapper(target = ReverseTarget.class, reverseConvertGenerate = true)",
                "@Immutable",
                "public record ReverseSource(",
                "    @ReverseAutoMapping(source = \"menuIds\", targetClass = ReverseTarget.class)",
                "    String menuIds",
                ") {}",
                ""),
            sourceFile("issue172reverse", "ReverseTarget.java",
                "package issue172reverse;",
                "import io.github.linpeilie.annotations.Immutable;",
                "@Immutable",
                "public record ReverseTarget(String menuIds) {}",
                ""));

        assertCompilationSucceeded(result);
        String reverseMapper = result.readGeneratedMapper("issue172reverse", "ReverseTargetToReverseSourceMapper");
        assertThat(countOccurrences(reverseMapper, "target = \"menuIds\"")).isEqualTo(1);
        assertThat(countOccurrences(reverseMapper, "source = \"menuIds\"")).isEqualTo(1);
    }

    @Test
    @DisplayName("普通 class 的 getter 仍按 JavaBean 规则解析属性名")
    void classGetterStillUsesJavaBeanPropertyName() throws Exception {
        CompilationResult result = compile("bean",
            mapperConfiguration("bean"),
            sourceFile("bean", "Source.java",
                "package bean;",
                "import io.github.linpeilie.annotations.AutoMapper;",
                "import io.github.linpeilie.annotations.AutoMapping;",
                "@AutoMapper(target = Target.class, reverseConvertGenerate = false)",
                "public class Source {",
                "    private String settlementCode;",
                "    @AutoMapping(target = \"code\", targetClass = Target.class, reverseConvertGenerate = false)",
                "    public String getSettlementCode() { return settlementCode; }",
                "    public void setSettlementCode(String settlementCode) { this.settlementCode = settlementCode; }",
                "}",
                ""),
            sourceFile("bean", "Target.java",
                "package bean;",
                "public class Target {",
                "    private String code;",
                "    public String getCode() { return code; }",
                "    public void setCode(String code) { this.code = code; }",
                "}",
                ""));

        assertCompilationSucceeded(result);
        String mapper = result.readGeneratedMapper("bean");
        assertThat(mapper).contains("source = \"settlementCode\"");
        assertThat(mapper).doesNotContain("source = \"getSettlementCode\"");
        assertThat(countOccurrences(mapper, "source = \"settlementCode\"")).isEqualTo(2);
    }

    private CompilationResult compile(String caseName, SourceFile... sources) throws IOException {
        Path sourceRoot = tempDir.resolve(caseName).resolve("src");
        Path classesDir = tempDir.resolve(caseName).resolve("classes");
        Path generatedDir = tempDir.resolve(caseName).resolve("generated");
        Files.createDirectories(classesDir);
        Files.createDirectories(generatedDir);

        List<File> sourceFiles = new ArrayList<File>();
        for (SourceFile source : sources) {
            Path file = sourceRoot.resolve(source.relativePath);
            Files.createDirectories(file.getParent());
            Files.write(file, source.content.getBytes(StandardCharsets.UTF_8));
            sourceFiles.add(file.toFile());
        }

        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        assertThat(compiler).as("tests must run on a JDK").isNotNull();

        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<JavaFileObject>();
        StandardJavaFileManager fileManager = compiler.getStandardFileManager(diagnostics, Locale.ROOT, StandardCharsets.UTF_8);
        try {
            fileManager.setLocation(StandardLocation.CLASS_OUTPUT, Collections.singletonList(classesDir.toFile()));
            fileManager.setLocation(StandardLocation.SOURCE_OUTPUT, Collections.singletonList(generatedDir.toFile()));
            fileManager.setLocation(StandardLocation.CLASS_PATH, classpathEntries());
            fileManager.setLocation(StandardLocation.ANNOTATION_PROCESSOR_PATH, classpathEntries());

            List<Processor> processors = Arrays.<Processor>asList(new AutoMapperProcessor(), new MappingProcessor());
            JavaCompiler.CompilationTask task = compiler.getTask(
                null,
                fileManager,
                diagnostics,
                Arrays.asList("-encoding", "UTF-8"),
                null,
                fileManager.getJavaFileObjectsFromFiles(sourceFiles));
            task.setProcessors(processors);
            boolean success = Boolean.TRUE.equals(task.call());
            return new CompilationResult(success, generatedDir, diagnostics);
        } finally {
            fileManager.close();
        }
    }

    private static List<File> classpathEntries() {
        String classpath = System.getProperty("java.class.path");
        List<File> entries = new ArrayList<File>();
        for (String entry : classpath.split(File.pathSeparator)) {
            if (entry != null && entry.length() > 0) {
                entries.add(new File(entry));
            }
        }
        return entries;
    }

    private static SourceFile mapperConfiguration(String packageName) {
        return sourceFile(packageName, "MapperConfiguration.java",
            "package " + packageName + ";",
            "import io.github.linpeilie.annotations.ComponentModelConfig;",
            "@ComponentModelConfig(componentModel = \"default\")",
            "public class MapperConfiguration {}",
            "");
    }

    private static SourceFile sourceFile(String packageName, String fileName, String... lines) {
        StringBuilder content = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) {
                content.append('\n');
            }
            content.append(lines[i]);
        }
        return new SourceFile(packageName + "/" + fileName, content.toString());
    }

    private static void assumeRecordsSupported() {
        assumeTrue(isRecordSupported(), "record tests require JDK 16+");
    }

    private static boolean isRecordSupported() {
        String spec = System.getProperty("java.specification.version");
        if (spec == null || spec.startsWith("1.")) {
            return false;
        }
        try {
            return Integer.parseInt(spec) >= 16;
        } catch (NumberFormatException ex) {
            return false;
        }
    }

    private static void assertCompilationSucceeded(CompilationResult result) {
        if (!result.success) {
            fail("Compilation failed:\n" + result.diagnosticsText());
        }
    }

    private static int countOccurrences(String content, String token) {
        int count = 0;
        int index = 0;
        while ((index = content.indexOf(token, index)) >= 0) {
            count++;
            index += token.length();
        }
        return count;
    }

    private static final class SourceFile {
        private final String relativePath;
        private final String content;

        private SourceFile(String relativePath, String content) {
            this.relativePath = relativePath;
            this.content = content;
        }
    }

    private static final class CompilationResult {
        private final boolean success;
        private final Path generatedDir;
        private final DiagnosticCollector<JavaFileObject> diagnostics;

        private CompilationResult(boolean success, Path generatedDir, DiagnosticCollector<JavaFileObject> diagnostics) {
            this.success = success;
            this.generatedDir = generatedDir;
            this.diagnostics = diagnostics;
        }

        private String readGeneratedMapper(String packageName) throws IOException {
            return readGeneratedMapper(packageName, null);
        }

        private String readGeneratedMapper(String packageName, String mapperNamePrefix) throws IOException {
            Path packageDir = generatedDir.resolve(packageName);
            List<Path> mappers = new ArrayList<Path>();
            if (Files.isDirectory(packageDir)) {
                try (Stream<Path> paths = Files.list(packageDir)) {
                    paths.forEach(path -> {
                        String fileName = path.getFileName().toString();
                        if (fileName.endsWith(".java") && fileName.contains("Mapper")
                            && !fileName.contains("Impl") && !fileName.contains("Adapter")
                            && (mapperNamePrefix == null || fileName.startsWith(mapperNamePrefix))) {
                            mappers.add(path);
                        }
                    });
                }
            }
            if (mappers.size() != 1) {
                fail("Expected one generated mapper in " + packageDir + " but found " + mappers
                    + "\nGenerated files:\n" + listGeneratedFiles()
                    + "\nDiagnostics:\n" + diagnosticsText());
            }
            return new String(Files.readAllBytes(mappers.get(0)), StandardCharsets.UTF_8);
        }

        private String listGeneratedFiles() throws IOException {
            if (!Files.exists(generatedDir)) {
                return "<generated dir missing>";
            }
            final List<String> files = new ArrayList<String>();
            try (Stream<Path> paths = Files.walk(generatedDir)) {
                paths.forEach(path -> {
                    if (Files.isRegularFile(path)) {
                        files.add(generatedDir.relativize(path).toString());
                    }
                });
            }
            return files.isEmpty() ? "<none>" : String.join("\n", files);
        }

        private String diagnosticsText() {
            return diagnostics.getDiagnostics().stream()
                .map(diagnostic -> diagnostic.getKind() + ": " + diagnostic.getMessage(Locale.ROOT))
                .collect(Collectors.joining("\n"));
        }
    }
}
