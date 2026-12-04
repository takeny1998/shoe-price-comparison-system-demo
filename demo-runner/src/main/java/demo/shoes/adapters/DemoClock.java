package demo.shoes.adapters;

import java.time.Instant;
import java.time.InstantSource;

public final class DemoClock implements InstantSource {
    private Instant now;

    public DemoClock(Instant now) {
        this.now = now;
    }

    @Override
    public Instant instant() {
        return now;
    }

    public void moveTo(Instant time) {
        now = time;
    }
}
