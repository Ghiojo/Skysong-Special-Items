package org.skysongdev.skysongitems.testsupport;

import com.zaxxer.hikari.HikariConfig;
import org.skysongdev.skysongitems.SkysongItems;
import org.skysongdev.skysongitems.database.Database;
import org.skysongdev.skysongitems.database.DatabaseSettings;

import java.util.UUID;

/**
 * The plugin as tests load it: its books live in a fresh in-memory H2 database instead
 * of the MySQL server named in config.yml. Without it, every test that loads the plugin
 * waits a second for HikariCP to give up on that server.
 */
public class TestSkysongItems extends SkysongItems {
    @Override
    protected Database openDatabase(DatabaseSettings settings) {
        HikariConfig poolConfig = new HikariConfig();
        // The database lives as long as the pool keeps a connection open, so it goes when the plugin disables.
        poolConfig.setJdbcUrl("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL");
        poolConfig.setMaximumPoolSize(2);
        poolConfig.setMinimumIdle(1);
        return new Database(poolConfig);
    }
}
