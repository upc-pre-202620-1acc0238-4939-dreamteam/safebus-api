package com.dreamteam.safebus.shared.domain.model;

import org.hibernate.boot.Metadata;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertTrue;

class StoredImageSchemaTest {

    @TempDir Path tmp;

    @Test
    void mysqlDdl_storesImageDataInAtLeastAMediumBlob() throws Exception {
        String ddl = createTableDdl("org.hibernate.dialect.MySQLDialect");

        assertTrue(ddl.toLowerCase(Locale.ROOT).matches("(?s).*\\bdata (mediumblob|longblob) not null.*"),
            "data column must be MEDIUMBLOB or larger on MySQL, was: " + ddl);
    }

    private String createTableDdl(String dialect) throws Exception {
        Path script = tmp.resolve("schema.sql");
        StandardServiceRegistry registry = new StandardServiceRegistryBuilder()
            .applySetting("hibernate.dialect", dialect)
            .applySetting("hibernate.boot.allow_jdbc_metadata_access", "false")
            .applySetting("jakarta.persistence.schema-generation.scripts.action", "create")
            .applySetting("jakarta.persistence.schema-generation.scripts.create-target", script.toString())
            .build();
        try {
            Metadata metadata = new MetadataSources(registry)
                .addAnnotatedClass(StoredImage.class)
                .buildMetadata();
            metadata.buildSessionFactory().close();
            return Files.readString(script);
        } finally {
            StandardServiceRegistryBuilder.destroy(registry);
        }
    }
}
