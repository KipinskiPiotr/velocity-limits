package io.github.kipinskipiotr.velocity.file;

import java.io.BufferedReader;
import java.io.FilterWriter;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Runs when the application is started with {@code --input=<file>} and optionally {@code --output=<file>}. */
@Component
class LoadFileCommand implements ApplicationRunner {

    static final String INPUT = "input";
    static final String OUTPUT = "output";

    private final LoadFileProcessor processor;

    LoadFileCommand(LoadFileProcessor processor) {
        this.processor = processor;
    }

    @Override
    public void run(ApplicationArguments args) throws IOException {
        if (!args.containsOption(INPUT)) {
            return;
        }
        Path input = Path.of(singleValue(args, INPUT));
        if (!Files.isRegularFile(input)) {
            throw new IllegalArgumentException("Input file does not exist: " + input.toAbsolutePath());
        }

        try (BufferedReader reader = Files.newBufferedReader(input, StandardCharsets.UTF_8);
             Writer writer = openOutput(args)) {
            processor.process(reader, writer);
        }
    }

    private static Writer openOutput(ApplicationArguments args) throws IOException {
        if (args.containsOption(OUTPUT)) {
            return Files.newBufferedWriter(Path.of(singleValue(args, OUTPUT)), StandardCharsets.UTF_8);
        }
        return new NonClosingWriter(new OutputStreamWriter(System.out, StandardCharsets.UTF_8));
    }

    private static String singleValue(ApplicationArguments args, String option) {
        List<String> values = args.getOptionValues(option);
        if (values.size() != 1 || values.getFirst().isBlank()) {
            throw new IllegalArgumentException("Expected exactly one value for --" + option);
        }
        return values.getFirst();
    }

    private static final class NonClosingWriter extends FilterWriter {

        NonClosingWriter(Writer out) {
            super(out);
        }

        @Override
        public void close() throws IOException {
            flush();
        }
    }
}
