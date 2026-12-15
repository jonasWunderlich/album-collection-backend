package com.hss.db;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;
import io.agroal.api.AgroalDataSource;
import io.quarkus.runtime.Startup;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Read-only access to the crawler's SQLite file {@code music.db} (contract: docs/SQLITE-SCHNITTSTELLE.md).
 * <p>
 * On startup it checks that the file exists and has the expected {@code meta.schemaVersion}, and reads the column
 * types from {@code columnInfo}. A row is turned into a JSON object with the right types ({@code json} columns parsed,
 * {@code boolean} columns as true/false, {@code NULL} left out) and then into a typed model with {@link DbMapper}.
 */
@Startup
@Singleton
public class MusicDatabase {

    private static final Logger LOG = Logger.getLogger(MusicDatabase.class);

    /** Schema version of the contract this backend is written for. */
    public static final String SCHEMA_VERSION = "1";

    private final AgroalDataSource dataSource;
    private final DbMapper mapper;
    private final ObjectMapper json;
    /** table → column → kind (text, integer, real, boolean, json). */
    private final Map<String, Map<String, String>> kinds;
    private final Map<String, String> meta;

    @Inject
    public MusicDatabase(AgroalDataSource dataSource, DbMapper mapper, ObjectMapper json,
                         @ConfigProperty(name = "music.db.path") String path) {
        this.dataSource = dataSource;
        this.mapper = mapper;
        this.json = json;

        Path file = Path.of(path).toAbsolutePath();
        if (!Files.isRegularFile(file)) {
            throw new IllegalStateException("music.db not found at " + file
                    + ". Set the path with music.db.path (or the environment variable MUSIC_DB_PATH).");
        }

        Map<String, String> metaValues = new HashMap<>();
        for (String[] row : query("SELECT \"key\", value FROM meta",
                rs -> new String[]{rs.getString(1), rs.getString(2)})) {
            metaValues.put(row[0], row[1]);
        }
        this.meta = Collections.unmodifiableMap(metaValues);
        String version = meta.get("schemaVersion");
        if (!SCHEMA_VERSION.equals(version)) {
            throw new IllegalStateException("music.db at " + file + " has schemaVersion " + version
                    + ", this backend expects " + SCHEMA_VERSION + ". Update the backend or export the database again.");
        }

        Map<String, Map<String, String>> loaded = new HashMap<>();
        for (String[] row : query("SELECT tableName, columnName, kind FROM columnInfo",
                rs -> new String[]{rs.getString(1), rs.getString(2), rs.getString(3)})) {
            loaded.computeIfAbsent(row[0], k -> new HashMap<>()).put(row[1], row[2]);
        }
        this.kinds = loaded;

        // also proves that the driver's native library loads (e.g. aarch64 on the Pi): it fails here otherwise
        String sqlite = query("SELECT sqlite_version()", rs -> rs.getString(1)).get(0);
        LOG.infof("Opened %s (schemaVersion %s, exported %s, SQLite %s)", file, version,
                meta.getOrDefault("exportedAt", "?"), sqlite);
    }

    /** A value of the {@code meta} table, e.g. {@code exportedAt}. */
    public Optional<String> meta(String key) {
        return Optional.ofNullable(meta.get(key));
    }

    // -------------------------------------------------------------------------
    // Queries
    // -------------------------------------------------------------------------

    @FunctionalInterface
    public interface RowReader<T> {
        T read(ResultSet rs) throws SQLException;
    }

    /** Runs a query and reads every row with {@code reader}. */
    public <T> List<T> query(String sql, RowReader<T> reader, Object... params) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                statement.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = statement.executeQuery()) {
                List<T> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(reader.read(rs));
                }
                return result;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Query failed: " + sql, e);
        }
    }

    /** All matching rows of {@code table} as typed models. */
    public <T> List<T> rows(String table, String sql, Class<T> type, Object... params) {
        return query(sql, rs -> mapper.convert(toNode(table, rs), type), params);
    }

    /** The first matching row of {@code table} as typed model. */
    public <T> Optional<T> row(String table, String sql, Class<T> type, Object... params) {
        return rows(table, sql, type, params).stream().findFirst();
    }

    /**
     * The current row as JSON object: column names as fields, values typed by {@code columnInfo},
     * {@code NULL} values left out.
     */
    public ObjectNode toNode(String table, ResultSet rs) throws SQLException {
        Map<String, String> columnKinds = kinds.getOrDefault(table, Map.of());
        ResultSetMetaData md = rs.getMetaData();
        ObjectNode node = JsonNodeFactory.instance.objectNode();
        for (int i = 1; i <= md.getColumnCount(); i++) {
            String column = md.getColumnLabel(i);
            Object value = rs.getObject(i);
            if (value == null) continue;
            String kind = columnKinds.getOrDefault(column, guessKind(md.getColumnType(i)));
            switch (kind) {
                case "json" -> node.set(column, parseJson(value.toString()));
                case "boolean" -> node.put(column, value instanceof Number n ? n.intValue() != 0 : Boolean.parseBoolean(value.toString()));
                case "integer" -> {
                    if (value instanceof Number n) node.put(column, n.longValue());
                    else node.put(column, value.toString());
                }
                case "real" -> {
                    if (value instanceof Number n) node.put(column, n.doubleValue());
                    else node.put(column, value.toString());
                }
                default -> node.put(column, value.toString());
            }
        }
        return node;
    }

    /** Parses a json column; text that is no valid JSON is kept as plain text. */
    public JsonNode parseJson(String text) {
        try {
            return json.readTree(text);
        } catch (Exception e) {
            return JsonNodeFactory.instance.stringNode(text);
        }
    }

    /** Reads a json column that holds a list of names, e.g. {@code ["Germs"]}. */
    public List<String> stringList(String text) {
        if (text == null || text.isBlank()) return null;
        JsonNode node = parseJson(text);
        List<String> result = new ArrayList<>();
        if (node.isArray()) {
            for (JsonNode element : node) {
                String value = DbMapper.textOf(element);
                if (value != null) result.add(value);
            }
        } else {
            String value = DbMapper.textOf(node);
            if (value != null) result.add(value);
        }
        return result;
    }

    private static String guessKind(int sqlType) {
        return switch (sqlType) {
            case Types.INTEGER, Types.BIGINT, Types.SMALLINT, Types.TINYINT -> "integer";
            case Types.REAL, Types.DOUBLE, Types.FLOAT, Types.NUMERIC, Types.DECIMAL -> "real";
            default -> "text";
        };
    }
}
