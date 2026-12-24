package com.shopstack;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Guard for production sources: no System.out, System.err or printStackTrace. These are the
 * patterns typical of AI-generated code; logging must go through SLF4J.
 */
class ForbiddenSourcePatternsTest {

  @Test
  void productionSourcesContainNoForbiddenPatterns() throws IOException {
    List<Path> files;
    try (Stream<Path> paths = Files.walk(Path.of("src/main/java"))) {
      files = paths.filter(path -> path.toString().endsWith(".java")).toList();
    }
    for (Path path : files) {
      String content = Files.readString(path);
      assertThat(content)
          .as("Found forbidden pattern in %s", path)
          .doesNotContain("System.out")
          .doesNotContain("System.err")
          .doesNotContain("printStackTrace");
    }
  }
}
