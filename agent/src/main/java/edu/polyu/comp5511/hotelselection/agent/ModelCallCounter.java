package edu.polyu.comp5511.hotelselection.agent;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

public final class ModelCallCounter {
    private final AtomicInteger calls = new AtomicInteger();
    private final String traceId = UUID.randomUUID().toString();

    void increment() {
        calls.incrementAndGet();
    }

    public int count() {
        return calls.get();
    }

    public String traceId() {
        return traceId;
    }
}
