package io.github.weepwood.auditkit.spring.storage;

import io.github.weepwood.auditkit.spring.config.AuditKitProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.util.Locale;

public class AuditSchemaInitializer {
    private static final Logger log = LoggerFactory.getLogger(AuditSchemaInitializer.class);
    private final DataSource dataSource;
    private final AuditKitProperties properties;

    public AuditSchemaInitializer(DataSource dataSource, AuditKitProperties properties) {
        this.dataSource = dataSource;
        this.properties = properties;
    }

    public void initialize() {
        if (!properties.getStorage().isInitializeSchema()) return;
        String database;
        try (Connection connection = dataSource.getConnection()) {
            database = connection.getMetaData().getDatabaseProductName().toLowerCase(Locale.ROOT);
        } catch (Exception ex) {
            throw new IllegalStateException("Cannot identify database for AuditKit schema initialization", ex);
        }
        String script = database.contains("postgres") ? "postgresql" : database.contains("mysql") || database.contains("mariadb") ? "mysql" : "h2";
        log.info("Initializing AuditKit schema for {} using schema-{}.sql", database, script);
        try {
            var resource = new ClassPathResource("io/github/weepwood/auditkit/schema/schema-" + script + ".sql");
            String ddl = resource.getContentAsString(StandardCharsets.UTF_8);
            String tableName = properties.getStorage().getTableName();
            if (!tableName.matches("[A-Za-z0-9_]+")) throw new IllegalArgumentException("Invalid audit table name");
            ddl = ddl.replace("audit_event", tableName);
            ResourceDatabasePopulator populator = new ResourceDatabasePopulator(new ByteArrayResource(ddl.getBytes(StandardCharsets.UTF_8)));
            populator.setContinueOnError(false);
            populator.execute(dataSource);
        } catch (Exception ex) {
            throw new IllegalStateException("Cannot initialize AuditKit schema", ex);
        }
        return;
    }
}
