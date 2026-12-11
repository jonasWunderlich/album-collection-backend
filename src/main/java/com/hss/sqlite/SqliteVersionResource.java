package com.hss.sqlite;

import io.agroal.api.AgroalDataSource;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.InternalServerErrorException;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Test-Endpunkt für die Umstellung auf SQLite: prüft, ob der xerial-Treiber
 * (inkl. nativer Bibliothek) im laufenden Programm funktioniert.
 */
@Path("/sqlite/version")
@Produces(MediaType.TEXT_PLAIN)
@Tag(name = "SQLite", description = "Test der SQLite-Anbindung")
public class SqliteVersionResource {

    @Inject
    AgroalDataSource dataSource;

    @GET
    @Operation(summary = "SQLite-Version", description = "Liefert das Ergebnis von SELECT sqlite_version().")
    public String version() {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("SELECT sqlite_version()")) {
            resultSet.next();
            return resultSet.getString(1);
        } catch (SQLException e) {
            throw new InternalServerErrorException("SQLite nicht erreichbar: " + e.getMessage(), e);
        }
    }
}
