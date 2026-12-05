package io.github.kipinskipiotr.velocity.api;

import io.github.kipinskipiotr.velocity.load.FundLoadService;
import io.github.kipinskipiotr.velocity.load.ProcessingResult;
import io.github.kipinskipiotr.velocity.request.InvalidLoadRequestException;
import io.github.kipinskipiotr.velocity.request.LoadRequest;
import io.github.kipinskipiotr.velocity.request.LoadRequestParser;
import io.github.kipinskipiotr.velocity.request.LoadResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/loads")
class LoadController {

    static final String REPLAYED_HEADER = "Idempotent-Replayed";
    static final String UNREADABLE_REQUEST =
            "request body must be a JSON object with id, customer_id, load_amount and time";

    private static final Logger log = LoggerFactory.getLogger(LoadController.class);

    private final LoadRequestParser parser;
    private final FundLoadService fundLoadService;

    LoadController(LoadRequestParser parser, FundLoadService fundLoadService) {
        this.parser = parser;
        this.fundLoadService = fundLoadService;
    }

    @PostMapping
    ResponseEntity<?> load(@RequestBody LoadRequest request) {
        ProcessingResult result = fundLoadService.process(parser.toAttempt(request));
        LoadResponse response = LoadResponse.from(result.decision());
        return switch (result) {
            case ProcessingResult.Decided decided -> ResponseEntity.ok(response);
            case ProcessingResult.Duplicate duplicate -> ResponseEntity.ok().header(REPLAYED_HEADER, "true").body(response);
            case ProcessingResult.ConflictingDuplicate duplicate -> ResponseEntity.of(ProblemDetail.forStatusAndDetail(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "load id was already used by this customer with a different amount or time")).build();
        };
    }

    @ExceptionHandler(InvalidLoadRequestException.class)
    ProblemDetail invalidRequest(InvalidLoadRequestException e) {
        log.warn("Rejecting invalid load request: {}", e.getMessage());
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ProblemDetail unreadableRequest(HttpMessageNotReadableException e) {
        log.warn("Rejecting unreadable load request: {}", e.getMostSpecificCause().getMessage());
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, UNREADABLE_REQUEST);
    }
}
