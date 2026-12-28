package com.shopstack;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Guard for production and test sources: no System.out, System.err, printStackTrace, or
 * local {@code var} (unless explicitly justified with a {@code var-ok:} comment on the
 * same line). These are common low-signal/AI-generated patterns; logging must go through
 * SLF4J and types must be explicit.
 */
@DisplayName("Forbidden Source Patterns")
class ForbiddenSourcePatternsTest {

	private static final Pattern VAR_USAGE = Pattern.compile("\\bvar\\s+[A-Za-z_][A-Za-z0-9_]*\\s*=");

	@Test
	void productionSourcesContainNoForbiddenPatterns() throws IOException {
		List<Path> files = new ArrayList<>();
		for (Path root : List.of(Path.of("src/main/java"), Path.of("src/test/java"))) {
			if (!Files.exists(root)) {
				continue;
			}
			try (Stream<Path> paths = Files.walk(root)) {
				paths.filter(path -> path.toString().endsWith(".java"))
					.filter(path -> !path.endsWith("ForbiddenSourcePatternsTest.java"))
					.forEach(files::add);
			}
		}
		List<String> violations = new ArrayList<>();
		for (Path path : files) {
			List<String> lines = Files.readAllLines(path);
			for (int i = 0; i < lines.size(); i++) {
				String line = lines.get(i);
				String where = path + ":" + (i + 1);
				if (line.contains("System.out") || line.contains("System.err") || line.contains("printStackTrace")) {
					violations.add(where + " contains forbidden console/stacktrace pattern");
				}
				Matcher matcher = VAR_USAGE.matcher(line);
				if (matcher.find() && !line.contains("var-ok:")) {
					violations.add(where + " uses 'var' without justification: " + line.trim());
				}
			}
		}
		assertThat(violations).as("Forbidden source patterns").isEmpty();
	}

}