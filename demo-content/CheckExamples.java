import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import javax.tools.ToolProvider;

import jdk.jshell.ErroneousSnippet;
import jdk.jshell.JShell;
import jdk.jshell.Snippet;
import jdk.jshell.SourceCodeAnalysis;

/**
 * Compiles and runs the Java examples of the Markdown sources, so the sample documents contain no wrong code.
 *
 * Usage: java demo-content/CheckExamples.java <file.md or folder> ...
 *
 * Fenced blocks:
 *   ```java         has to compile (as Java 21) and run without an exception
 *   ```java error   must not compile
 *   ```java throws  has to compile and end with an exception
 *   ```java compile has to compile and is not run
 *   ```output       exactly what the java block right before it prints
 *
 * A block is a list of types, methods and statements. Types become top-level types, methods become static methods and
 * statements the body of main. The usual packages are imported (see IMPORTS), so the examples don't show imports.
 */
public class CheckExamples {

	private static final String IMPORTS = Stream.of("java.io", "java.math", "java.nio.charset", "java.nio.file",
			"java.nio.file.attribute", "java.text", "java.time", "java.time.format", "java.time.temporal",
			"java.time.zone", "java.util", "java.util.concurrent", "java.util.concurrent.atomic",
			"java.util.concurrent.locks", "java.util.function", "java.util.regex", "java.util.stream",
			"java.lang.ref", "java.lang.reflect").map(p -> "import " + p + ".*;\n").reduce("", String::concat);

	private record Block(int line, String mode, String code, String output) {
	}

	public static void main(String[] args) throws Exception {
		int blocks = 0;
		int failed = 0;
		for (String arg : args) {
			for (Path file : markdownFiles(Path.of(arg))) {
				for (Block block : read(file)) {
					blocks++;
					String problem = check(block);
					if (problem != null) {
						failed++;
						System.out.printf("%s:%d %s%n%n", file, block.line(), problem);
					}
				}
			}
		}
		System.out.printf("%d example(s) checked, %d wrong%n", blocks, failed);
		System.exit(failed == 0 ? 0 : 1);
	}

	private static List<Path> markdownFiles(Path path) throws IOException {
		if (!Files.isDirectory(path))
			return List.of(path);
		try (Stream<Path> files = Files.walk(path)) {
			return files.filter(f -> f.toString().endsWith(".md")).sorted().toList();
		}
	}

	private static List<Block> read(Path file) throws IOException {
		List<Block> blocks = new ArrayList<>();
		List<String> lines = Files.readAllLines(file);
		for (int i = 0; i < lines.size(); i++) {
			String fence = lines.get(i);
			if (!fence.startsWith("```"))
				continue;
			int start = i + 1;
			StringBuilder text = new StringBuilder();
			while (++i < lines.size() && !lines.get(i).startsWith("```"))
				text.append(lines.get(i)).append('\n');
			String info = fence.substring(3).strip();
			if (info.equals("output")) {
				Block last = blocks.removeLast();
				blocks.add(new Block(last.line(), last.mode(), last.code(), text.toString()));
			} else if (info.equals("java") || info.startsWith("java ")) {
				blocks.add(new Block(start, info.substring(4).strip(), text.toString(), null));
			}
		}
		return blocks;
	}

	/** The problem with the block, or null if it is right. */
	private static String check(Block block) throws Exception {
		Path dir = Files.createTempDirectory("kg-example");
		try {
			String source = toCompilationUnit(block.code());
			if (source == null)
				return block.mode().equals("error") ? null : "cannot be parsed";
			Path file = Files.writeString(dir.resolve("Main.java"), source);
			ByteArrayOutputStream messages = new ByteArrayOutputStream();
			int result = ToolProvider.getSystemJavaCompiler().run(null, messages, messages, "--release", "21", "-nowarn",
					"-proc:none", "-encoding", "UTF-8", "-d", dir.toString(), file.toString());
			if (block.mode().equals("error"))
				return result == 0 ? "compiles, but is marked as an error" : null;
			if (result != 0)
				return "does not compile:\n" + messages.toString(StandardCharsets.UTF_8);
			return block.mode().equals("compile") ? null : run(dir, block);
		} finally {
			try (Stream<Path> files = Files.walk(dir)) {
				files.sorted((a, b) -> b.compareTo(a)).forEach(f -> f.toFile().delete());
			}
		}
	}

	private static String run(Path dir, Block block) throws Exception {
		Path out = dir.resolve("out.txt");
		Path err = dir.resolve("err.txt");
		Process process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
				"-Dstdout.encoding=UTF-8", "-Dfile.encoding=UTF-8", "-Duser.language=en", "-Duser.country=US",
				"-cp", dir.toString(), "Main").directory(dir.toFile()).redirectOutput(out.toFile())
				.redirectError(err.toFile()).start();
		process.getOutputStream().close();
		if (!process.waitFor(20, TimeUnit.SECONDS)) {
			process.destroyForcibly().waitFor();
			return "did not end within 20 seconds";
		}
		String errors = Files.readString(err);
		boolean threw = process.exitValue() != 0;
		if (threw != block.mode().equals("throws"))
			return threw ? "failed:\n" + errors : "ran without an exception, but is marked as throws";
		if (block.output() == null)
			return null;
		String printed = Files.readString(out).replace("\r\n", "\n").stripTrailing();
		return printed.equals(block.output().stripTrailing()) ? null
				: "prints:\n" + printed + "\nbut the text says:\n" + block.output();
	}

	/** Null if the code cannot be parsed. */
	private static String toCompilationUnit(String code) {
		StringBuilder imports = new StringBuilder(IMPORTS);
		StringBuilder types = new StringBuilder();
		StringBuilder methods = new StringBuilder();
		StringBuilder statements = new StringBuilder();
		try (JShell shell = JShell.builder().executionEngine("local").build()) {
			SourceCodeAnalysis analysis = shell.sourceCodeAnalysis();
			String rest = code;
			while (!rest.isBlank()) {
				SourceCodeAnalysis.CompletionInfo info = analysis.analyzeCompletion(rest);
				String source = info.source();
				if (source == null) {
					// Only a comment is left, or the code is incomplete
					if (rest.lines().allMatch(l -> l.isBlank() || l.strip().startsWith("//")))
						break;
					return null;
				}
				List<Snippet> snippets = analysis.sourceToSnippets(source);
				Snippet snippet = snippets.isEmpty() ? null : snippets.getFirst();
				if (snippet instanceof ErroneousSnippet)
					statements.append(source).append('\n');
				else if (snippet != null)
					switch (snippet.kind()) {
						case IMPORT -> imports.append(source).append('\n');
						case TYPE_DECL -> types.append(withoutPublic(source)).append('\n');
						case METHOD -> methods.append(asStatic(source)).append('\n');
						default -> statements.append(source).append(source.stripTrailing().endsWith(";")
								|| source.stripTrailing().endsWith("}") ? "\n" : ";\n");
					}
				rest = info.remaining();
			}
		}
		return imports + "public class Main {\n" + methods + "public static void main(String[] args) throws Throwable {\n"
				+ statements + "}\n}\n" + types;
	}

	private static String withoutPublic(String type) {
		return Pattern.compile("^((?:\\s|//.*\\n|@\\w+(?:\\([^)]*\\))?)*)public ").matcher(type).replaceFirst("$1");
	}

	private static String asStatic(String method) {
		String code = Pattern.compile("^((?:\\s|//.*\\n)*)").matcher(method).replaceFirst("");
		return code.startsWith("static ") || code.contains(" static ") && code.indexOf(" static ") < code.indexOf('(')
				? code : code.startsWith("@") ? code.replaceFirst("\\n", "\nstatic ") : "static " + code;
	}
}
