package io.github.kipinskipiotr.velocity.api;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@ExtendWith(OutputCaptureExtension.class)
class LoadControllerTest {

    private static final String MONDAY = "2000-01-03";

    @Autowired
    MockMvcTester mvc;

    @Test
    void acceptsLoadWithinLimits() {
        MvcTestResult result = post(load("1", "100", "$1000.00", MONDAY + "T10:00:00Z"));

        assertThat(result).hasStatusOk()
                .doesNotContainHeader(LoadController.REPLAYED_HEADER)
                .bodyJson().isEqualTo("{\"id\":\"1\",\"customer_id\":\"100\",\"accepted\":true}");
    }

    @Test
    void declinesLoadOverDailyAmountWithOk() {
        post(load("1", "100", "$3000.00", MONDAY + "T10:00:00Z"));

        assertThat(post(load("2", "100", "$3000.00", MONDAY + "T11:00:00Z"))).hasStatusOk()
                .bodyJson().isEqualTo("{\"id\":\"2\",\"customer_id\":\"100\",\"accepted\":false}");
    }

    @Test
    void replaysFirstDecisionForDuplicate() {
        post(load("1", "100", "$3000.00", MONDAY + "T10:00:00Z"));
        post(load("2", "100", "$3000.00", MONDAY + "T11:00:00Z"));

        assertThat(post(load("2", "100", "$3000.00", MONDAY + "T11:00:00Z"))).hasStatusOk()
                .hasHeader(LoadController.REPLAYED_HEADER, "true")
                .bodyJson().isEqualTo("{\"id\":\"2\",\"customer_id\":\"100\",\"accepted\":false}");
    }

    @Test
    void rejectsDuplicateWithDifferentPayload() {
        post(load("1", "100", "$100.00", MONDAY + "T10:00:00Z"));

        assertThat(post(load("1", "100", "$200.00", MONDAY + "T10:00:00Z")))
                .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)
                .hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .bodyJson().extractingPath("$.detail")
                .isEqualTo("load id was already used by this customer with a different amount or time");
    }

    @Test
    void rejectsInvalidAmountWithProblemDetail() {
        MvcTestResult result = post(load("1", "100", "$1.234", MONDAY + "T10:00:00Z"));

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST)
                .hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .bodyJson().extractingPath("$.detail").isEqualTo("load_amount is not a dollar amount like $123.45: $1.234");
    }

    @Test
    void rejectsMalformedJsonWithProblemDetail(CapturedOutput output) {
        assertThat(post("{\"id\":\"1\",")).hasStatus(HttpStatus.BAD_REQUEST)
                .hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .bodyJson().extractingPath("$.detail").isEqualTo(LoadController.UNREADABLE_REQUEST);
        assertThat(output).contains("WARN").contains("Rejecting unreadable load request");
    }

    private MvcTestResult post(String body) {
        return mvc.post().uri("/api/v1/loads").contentType(MediaType.APPLICATION_JSON).content(body).exchange();
    }

    private static String load(String id, String customerId, String amount, String time) {
        return "{\"id\":\"%s\",\"customer_id\":\"%s\",\"load_amount\":\"%s\",\"time\":\"%s\"}"
                .formatted(id, customerId, amount, time);
    }
}
