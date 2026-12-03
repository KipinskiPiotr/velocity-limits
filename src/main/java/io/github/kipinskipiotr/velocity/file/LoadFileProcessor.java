package io.github.kipinskipiotr.velocity.file;

import io.github.kipinskipiotr.velocity.load.FundLoadService;
import io.github.kipinskipiotr.velocity.load.LoadAttempt;
import io.github.kipinskipiotr.velocity.load.ProcessingResult;
import io.github.kipinskipiotr.velocity.request.InvalidLoadRequestException;
import io.github.kipinskipiotr.velocity.request.LoadRequestParser;
import io.github.kipinskipiotr.velocity.request.LoadResponse;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.Writer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Processes load attempts line by line. Invalid lines are logged and skipped; any other failure stops
 * the processing, because every later decision depends on the state left by the earlier ones.
 */
@Component
class LoadFileProcessor {

    private static final Logger log = LoggerFactory.getLogger(LoadFileProcessor.class);

    private final LoadRequestParser parser;
    private final FundLoadService fundLoadService;
    private final JsonMapper jsonMapper;

    LoadFileProcessor(LoadRequestParser parser, FundLoadService fundLoadService, JsonMapper jsonMapper) {
        this.parser = parser;
        this.fundLoadService = fundLoadService;
        this.jsonMapper = jsonMapper;
    }

    ProcessingSummary process(BufferedReader input, Writer output) throws IOException {
        int accepted = 0;
        int declined = 0;
        int duplicates = 0;
        int invalid = 0;
        int lineNumber = 0;

        String line;
        while ((line = input.readLine()) != null) {
            lineNumber++;
            if (line.isBlank()) {
                continue;
            }
            MDC.put("line", String.valueOf(lineNumber));
            try {
                LoadAttempt attempt = parser.parse(line);
                ProcessingResult result = fundLoadService.process(attempt);
                switch (result) {
                    case ProcessingResult.Duplicate duplicate -> duplicates++;
                    case ProcessingResult.ConflictingDuplicate duplicate -> duplicates++;
                    case ProcessingResult.Decided decided -> {
                        if (decided.decision().accepted()) {
                            accepted++;
                        } else {
                            declined++;
                        }
                        output.write(jsonMapper.writeValueAsString(LoadResponse.from(decided.decision())));
                        output.write(System.lineSeparator());
                    }
                }
            } catch (InvalidLoadRequestException e) {
                invalid++;
                log.warn("Skipping invalid line {}: {}", lineNumber, e.getMessage());
            } finally {
                MDC.remove("line");
            }
        }
        output.flush();

        ProcessingSummary summary = new ProcessingSummary(accepted, declined, duplicates, invalid);
        log.info("Processed {} lines: {}", lineNumber, summary);
        return summary;
    }
}
