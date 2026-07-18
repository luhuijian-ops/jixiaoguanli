package com.hr.performance.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;

/**
 * Validates that the application starts against the expected database.
 * Prevents accidental connection to a wrong or newly created database.
 * Runs before any other CommandLineRunner that may modify data.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class DatabaseConnectionValidator implements CommandLineRunner {

    private static final String EXPECTED_DATABASE = "hr_performance";

    @Autowired
    private DataSource dataSource;

    @Override
    public void run(String... args) throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            String actualDatabase = connection.getCatalog();
            if (actualDatabase == null || !EXPECTED_DATABASE.equalsIgnoreCase(actualDatabase)) {
                throw new IllegalStateException(
                        String.format("Connected to wrong database: expected '%s' but found '%s'. Aborting startup.",
                                EXPECTED_DATABASE, actualDatabase)
                );
            }
        }
    }
}
