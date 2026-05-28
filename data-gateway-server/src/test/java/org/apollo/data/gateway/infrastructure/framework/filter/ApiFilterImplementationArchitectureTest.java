package org.apollo.data.gateway.infrastructure.framework.filter;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

class ApiFilterImplementationArchitectureTest {

    @Test
    void filterImplementationsDoNotCallReactorContextBlockingHelpersDirectly() throws IOException {
        Path filterDir = Path.of("src/main/java/org/apollo/data/gateway/infrastructure/framework/filter");

        try (Stream<Path> paths = Files.list(filterDir)) {
            List<Path> offenders = paths
                    .filter(path -> path.getFileName().toString().endsWith("ApiFilter.java")
                            || path.getFileName().toString().endsWith("Filter.java"))
                    .filter(path -> !path.getFileName().toString().equals("ApiFilter.java"))
                    .filter(this::containsDirectReactorContextBlockingHelperCall)
                    .toList();

            org.assertj.core.api.Assertions.assertThat(offenders)
                    .as("Filter implementations should use ApiFilterExecutionSupport instead of ReactorRequestContextHolder.fromCallable/fromRunnable")
                    .isEmpty();
        }
    }

    private boolean containsDirectReactorContextBlockingHelperCall(Path path) {
        try {
            String source = Files.readString(path);
            return source.contains("ReactorRequestContextHolder.fromCallable(")
                    || source.contains("ReactorRequestContextHolder.fromRunnable(");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
