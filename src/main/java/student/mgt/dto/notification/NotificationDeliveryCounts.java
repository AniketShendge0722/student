package student.mgt.dto.notification;

public class NotificationDeliveryCounts {

    private final long total;
    private final long pending;
    private final long processing;
    private final long sent;
    private final long failed;
    private final long unknown;

    public NotificationDeliveryCounts(
            Long total,
            Long pending,
            Long processing,
            Long sent,
            Long failed,
            Long unknown) {

        this.total = total == null ? 0 : total;
        this.pending = pending == null ? 0 : pending;
        this.processing = processing == null ? 0 : processing;
        this.sent = sent == null ? 0 : sent;
        this.failed = failed == null ? 0 : failed;
        this.unknown = unknown == null ? 0 : unknown;
    }

    public long getTotal() {
        return total;
    }

    public long getPending() {
        return pending;
    }

    public long getProcessing() {
        return processing;
    }

    public long getSent() {
        return sent;
    }

    public long getFailed() {
        return failed;
    }

    public long getUnknown() {
        return unknown;
    }
}