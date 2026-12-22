package org.skysongdev.skysongitems.testsupport;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;

/** Keeps every record logged to the logger it is added to. */
public final class RecordedLogs extends Handler {
    private final List<LogRecord> records = new ArrayList<>();

    @Override
    public void publish(LogRecord logRecord) {
        records.add(logRecord);
    }

    @Override
    public void flush() {
        // Nothing is buffered.
    }

    @Override
    public void close() {
        // Nothing to release.
    }

    /** The records logged so far, oldest first. */
    public List<LogRecord> records() {
        return records;
    }
}
