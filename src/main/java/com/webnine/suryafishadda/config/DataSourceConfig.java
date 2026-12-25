package com.webnine.suryafishadda.config;

import com.webnine.suryafishadda.v9.db.*;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;
import java.io.File;

/** Cloud, this PC's MySQL, or the built-in file database: the choice and its rules are in v9/db/DbChooser (V9.0). */
@Configuration
public class DataSourceConfig {
    private static final Logger log = LoggerFactory.getLogger(DataSourceConfig.class);

    @Bean
    public DbTarget dbTarget(FishAddaProperties props) {
        DbTarget t = DbChooser.choose(DataSourceSettings.of(props), DbChooser::login);
        log.info("Database: {}", t);
        return t;
    }

    @Bean
    public DataSource dataSource(DbTarget t) {
        HikariDataSource ds = new HikariDataSource();
        ds.setPoolName("fishadda");
        ds.setMaximumPoolSize(8);
        ds.setConnectionTimeout(10_000);
        ds.setJdbcUrl(t.url());
        ds.setUsername(t.user());
        ds.setPassword(t.password());
        if (DbTarget.OFFLINE.equals(t.kind())) new File("data").mkdirs();
        else {
            // V8.2: a query that never answers must fail (and be logged) instead of freezing the start-up for ever (Render: "no open ports detected")
            ds.addDataSourceProperty("connectTimeout", "15000");
            ds.addDataSourceProperty("socketTimeout", "90000");
        }
        return ds;
    }
}
