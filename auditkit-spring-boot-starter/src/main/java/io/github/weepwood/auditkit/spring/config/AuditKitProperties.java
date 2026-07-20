package io.github.weepwood.auditkit.spring.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@ConfigurationProperties("auditkit")
public class AuditKitProperties {
    private boolean enabled = true;
    private final Trace trace = new Trace();
    private final Storage storage = new Storage();
    private final Dispatch dispatch = new Dispatch();
    private final SlowRequest slowRequest = new SlowRequest();
    private final Api api = new Api();
    private final Retention retention = new Retention();
    private final Masking masking = new Masking();

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public Trace getTrace() { return trace; }
    public Storage getStorage() { return storage; }
    public Dispatch getDispatch() { return dispatch; }
    public SlowRequest getSlowRequest() { return slowRequest; }
    public Api getApi() { return api; }
    public Retention getRetention() { return retention; }
    public Masking getMasking() { return masking; }

    public static class Trace {
        private boolean enabled = true;
        private String headerName = "X-Trace-Id";
        private boolean acceptIncoming = true;
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public String getHeaderName() { return headerName; }
        public void setHeaderName(String headerName) { this.headerName = headerName; }
        public boolean isAcceptIncoming() { return acceptIncoming; }
        public void setAcceptIncoming(boolean acceptIncoming) { this.acceptIncoming = acceptIncoming; }
    }

    public static class Storage {
        private boolean initializeSchema = true;
        private String tableName = "audit_event";
        public boolean isInitializeSchema() { return initializeSchema; }
        public void setInitializeSchema(boolean initializeSchema) { this.initializeSchema = initializeSchema; }
        public String getTableName() { return tableName; }
        public void setTableName(String tableName) { this.tableName = tableName; }
    }

    public static class Dispatch {
        private boolean async = true;
        private int queueCapacity = 2_000;
        private int shutdownAwaitSeconds = 10;
        public boolean isAsync() { return async; }
        public void setAsync(boolean async) { this.async = async; }
        public int getQueueCapacity() { return queueCapacity; }
        public void setQueueCapacity(int queueCapacity) { this.queueCapacity = queueCapacity; }
        public int getShutdownAwaitSeconds() { return shutdownAwaitSeconds; }
        public void setShutdownAwaitSeconds(int value) { this.shutdownAwaitSeconds = value; }
    }

    public static class SlowRequest {
        private boolean enabled = true;
        private Duration threshold = Duration.ofSeconds(1);
        private int maxRoutes = 500;
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public Duration getThreshold() { return threshold; }
        public void setThreshold(Duration threshold) { this.threshold = threshold; }
        public int getMaxRoutes() { return maxRoutes; }
        public void setMaxRoutes(int maxRoutes) { this.maxRoutes = maxRoutes; }
    }

    public static class Api {
        private boolean enabled = false;
        private String basePath = "/auditkit/api";
        private int maxExportRows = 50_000;
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public String getBasePath() { return basePath; }
        public void setBasePath(String basePath) { this.basePath = basePath; }
        public int getMaxExportRows() { return maxExportRows; }
        public void setMaxExportRows(int maxExportRows) { this.maxExportRows = maxExportRows; }
    }

    public static class Retention {
        private boolean enabled = true;
        private int days = 180;
        private String cron = "0 30 2 * * *";
        private int batchSize = 5_000;
        private boolean archiveBeforeDelete = true;
        private Path archiveDirectory = Path.of("audit-archive");
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public int getDays() { return days; }
        public void setDays(int days) { this.days = days; }
        public String getCron() { return cron; }
        public void setCron(String cron) { this.cron = cron; }
        public int getBatchSize() { return batchSize; }
        public void setBatchSize(int batchSize) { this.batchSize = batchSize; }
        public boolean isArchiveBeforeDelete() { return archiveBeforeDelete; }
        public void setArchiveBeforeDelete(boolean value) { this.archiveBeforeDelete = value; }
        public Path getArchiveDirectory() { return archiveDirectory; }
        public void setArchiveDirectory(Path value) { this.archiveDirectory = value; }
    }

    public static class Masking {
        private int maxPayloadLength = 16_384;
        private List<String> sensitiveKeys = new ArrayList<>(List.of(
                "password", "passwd", "secret", "token", "authorization", "cookie",
                "idCard", "identityNumber", "phone", "mobile"
        ));
        public int getMaxPayloadLength() { return maxPayloadLength; }
        public void setMaxPayloadLength(int value) { this.maxPayloadLength = value; }
        public List<String> getSensitiveKeys() { return sensitiveKeys; }
        public void setSensitiveKeys(List<String> value) { this.sensitiveKeys = value; }
    }
}
