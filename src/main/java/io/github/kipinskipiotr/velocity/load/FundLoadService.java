package io.github.kipinskipiotr.velocity.load;

import io.github.kipinskipiotr.velocity.limits.CustomerActivity;
import io.github.kipinskipiotr.velocity.limits.CustomerLimitsProvider;
import io.github.kipinskipiotr.velocity.limits.VelocityLimits;
import io.github.kipinskipiotr.velocity.limits.VelocityLimitsChecker;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Decides on load attempts. Each attempt runs in one transaction that first locks the customer, so concurrent
 * attempts of the same customer are evaluated one after another and cannot both use the same remaining limit.
 * Attempts of different customers do not block each other.
 */
@Service
public class FundLoadService {

    private static final Logger log = LoggerFactory.getLogger(FundLoadService.class);

    private final LoadAttemptRepository repository;
    private final CustomerLimitsProvider limitsProvider;
    private final VelocityLimitsChecker limitsChecker;

    FundLoadService(LoadAttemptRepository repository, CustomerLimitsProvider limitsProvider,
                    VelocityLimitsChecker limitsChecker) {
        this.repository = repository;
        this.limitsProvider = limitsProvider;
        this.limitsChecker = limitsChecker;
    }

    @Transactional
    public ProcessingResult process(LoadAttempt attempt) {
        repository.createCustomerIfMissing(attempt.customerId());
        repository.lockCustomer(attempt.customerId());

        Optional<RecordedAttempt> previous = repository.findAttempt(attempt.customerId(), attempt.loadId());
        if (previous.isPresent()) {
            return duplicate(attempt, previous.get());
        }

        VelocityLimits limits = limitsProvider.limitsFor(attempt.customerId());
        CustomerActivity activity = repository.findAcceptedActivity(attempt.customerId(), UtcWindows.of(attempt.time()));
        LoadDecision decision = limitsChecker.firstViolation(attempt.amount(), activity, limits)
                .map(reason -> LoadDecision.declined(attempt, reason))
                .orElseGet(() -> LoadDecision.accepted(attempt));

        repository.save(attempt, decision);

        if (decision.accepted()) {
            log.debug("Load {} of customer {} accepted: amount={}, {}", attempt.loadId(), attempt.customerId(), attempt.amount(), activity);
        } else {
            log.info("Load {} of customer {} declined: reason={}, amount={}, {}",
                    attempt.loadId(), attempt.customerId(), decision.declineReason(), attempt.amount(), activity);
        }
        return new ProcessingResult.Decided(decision);
    }

    private static ProcessingResult duplicate(LoadAttempt attempt, RecordedAttempt previous) {
        if (previous.hasSamePayloadAs(attempt)) {
            log.info("Duplicate load {} of customer {}", attempt.loadId(), attempt.customerId());
            return new ProcessingResult.Duplicate(previous.decision());
        }
        log.warn("Duplicate load {} of customer {} with a payload different from the first attempt: "
                        + "amount={} vs {}, time={} vs {}",
                attempt.loadId(), attempt.customerId(),
                attempt.amount(), previous.attempt().amount(), attempt.time(), previous.attempt().time());
        return new ProcessingResult.ConflictingDuplicate(previous.decision());
    }
}
