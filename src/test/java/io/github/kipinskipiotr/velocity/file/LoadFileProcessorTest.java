package io.github.kipinskipiotr.velocity.file;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.BufferedReader;
import java.io.StringReader;
import java.io.StringWriter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class LoadFileProcessorTest {

    @Autowired
    LoadFileProcessor processor;

    @Test
    void writesOneResponsePerDecisionAndSkipsDuplicatesAndInvalidLines() throws Exception {
        String input = """
                {"id":"1","customer_id":"7","load_amount":"$3000.00","time":"2000-01-03T10:00:00Z"}
                {"id":"2","customer_id":"7","load_amount":"$3000.00","time":"2000-01-03T11:00:00Z"}
                this is not json

                {"id":"1","customer_id":"7","load_amount":"$10.00","time":"2000-01-03T12:00:00Z"}
                {"id":"3","customer_id":"7","load_amount":"-$1.00","time":"2000-01-03T13:00:00Z"}
                {"id":"1","customer_id":"8","load_amount":"$10.00","time":"2000-01-03T14:00:00Z"}
                """;
        StringWriter output = new StringWriter();

        ProcessingSummary summary = processor.process(new BufferedReader(new StringReader(input)), output);

        assertThat(output.toString().lines()).containsExactly(
                "{\"id\":\"1\",\"customer_id\":\"7\",\"accepted\":true}",
                "{\"id\":\"2\",\"customer_id\":\"7\",\"accepted\":false}",
                "{\"id\":\"1\",\"customer_id\":\"8\",\"accepted\":true}");
        assertThat(summary).isEqualTo(new ProcessingSummary(2, 1, 1, 2));
    }
}
