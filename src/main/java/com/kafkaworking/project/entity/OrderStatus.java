package com.kafkaworking.project.entity;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;

/** State machine of an order: the only place that says which status changes are allowed. */
public enum OrderStatus {
    PENDING, AWAITING_PAYMENT, PAID, COMPLETED, PAYMENT_FAILED, PAYMENT_EXPIRED, OUT_OF_STOCK, FAILED;

    /** The statuses an order may move to from this one. Finished statuses have none. */
    public Set<OrderStatus> next() {
        return switch (this) {
            case PENDING -> EnumSet.of(AWAITING_PAYMENT, COMPLETED, PAYMENT_FAILED, PAYMENT_EXPIRED,
                    OUT_OF_STOCK, FAILED);
            case AWAITING_PAYMENT -> EnumSet.of(COMPLETED, PAYMENT_FAILED, PAYMENT_EXPIRED, FAILED);
            // PAID is only used on events, never stored on an order
            case PAID, COMPLETED, PAYMENT_FAILED, PAYMENT_EXPIRED, OUT_OF_STOCK, FAILED ->
                EnumSet.noneOf(OrderStatus.class);
        };
    }

    /** The statuses from which an order may move to {@code target}. */
    public static Set<OrderStatus> allowedBefore(OrderStatus target) {
        Set<OrderStatus> sources = EnumSet.noneOf(OrderStatus.class);
        Arrays.stream(values()).filter(status -> status.next().contains(target)).forEach(sources::add);
        return sources;
    }
}
