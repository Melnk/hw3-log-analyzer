package academy.stats;

import academy.model.LogEntry;

public interface StatsCollector {
    void consume(LogEntry entry);

    StatsResult build();
}
