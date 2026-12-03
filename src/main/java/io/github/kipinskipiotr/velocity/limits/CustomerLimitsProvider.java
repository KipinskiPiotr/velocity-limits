package io.github.kipinskipiotr.velocity.limits;

/**
 * Source of a customer's limits. Limits would normally depend on the customer's plan, owned by another service;
 * this application only has the configured defaults.
 */
public interface CustomerLimitsProvider {

    VelocityLimits limitsFor(String customerId);
}
