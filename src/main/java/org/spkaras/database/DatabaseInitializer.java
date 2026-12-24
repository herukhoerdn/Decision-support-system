package org.spkaras.database;

import org.spkaras.config.DatabaseConfig;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.SQLException;

public class DatabaseInitializer {

    public static void initialize() {

        try (Connection connection =
                     DatabaseConfig.getConnection();
             Statement statement = connection.createStatement()) {

            statement.execute("PRAGMA foreign_keys = ON");

            // 1. Data pegawai
            statement.execute("""
                CREATE TABLE IF NOT EXISTS employees (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    code TEXT NOT NULL UNIQUE,
                    initials TEXT NOT NULL,
                    position TEXT NOT NULL,
                    employment_status TEXT NOT NULL
                )
            """);

            // 2. Periode penilaian
            statement.execute("""
                CREATE TABLE IF NOT EXISTS assessment_periods (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    period_name TEXT NOT NULL,
                    working_days INTEGER NOT NULL CHECK(working_days > 0),
                    created_at TEXT DEFAULT CURRENT_TIMESTAMP
                )
            """);

            // 3. Kriteria dan bobot
            statement.execute("""
                CREATE TABLE IF NOT EXISTS criteria (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    code TEXT NOT NULL UNIQUE,
                    name TEXT NOT NULL,
                    type TEXT NOT NULL
                        CHECK(type IN ('Benefit', 'Cost')),
                    weight REAL NOT NULL CHECK(weight >= 0),
                    data_source TEXT
                )
            """);

            // 4. Subkriteria
            statement.execute("""
                CREATE TABLE IF NOT EXISTS subcriteria (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    criteria_id INTEGER NOT NULL,
                    label TEXT NOT NULL,
                    min_value REAL,
                    max_value REAL,
                    numeric_value REAL NOT NULL,
                    FOREIGN KEY (criteria_id)
                        REFERENCES criteria(id),
                    UNIQUE(criteria_id, label)
                )
            """);

            // 5. Rekap absensi
            statement.execute("""
                CREATE TABLE IF NOT EXISTS attendance_records (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    employee_id INTEGER NOT NULL,
                    period_id INTEGER NOT NULL,
                    present_days INTEGER NOT NULL,
                    sick_days INTEGER NOT NULL,
                    permission_days INTEGER NOT NULL,
                    absent_days INTEGER NOT NULL,
                    late_count INTEGER NOT NULL CHECK(late_count >= 0),

                    FOREIGN KEY (employee_id)
                        REFERENCES employees(id),

                    FOREIGN KEY (period_id)
                        REFERENCES assessment_periods(id),

                    UNIQUE(employee_id, period_id)
                )
            """);

            // 6. Penilaian Lurah
            statement.execute("""
                CREATE TABLE IF NOT EXISTS performance_assessments (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    employee_id INTEGER NOT NULL,
                    period_id INTEGER NOT NULL,
                    criteria_id INTEGER NOT NULL,
                    predicate TEXT NOT NULL,
                    numeric_value REAL NOT NULL,

                    FOREIGN KEY (employee_id)
                        REFERENCES employees(id),

                    FOREIGN KEY (period_id)
                        REFERENCES assessment_periods(id),

                    FOREIGN KEY (criteria_id)
                        REFERENCES criteria(id),

                    UNIQUE(employee_id, period_id, criteria_id)
                )
            """);

            // 7. Riwayat perhitungan
            statement.execute("""
                CREATE TABLE IF NOT EXISTS calculation_runs (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    period_id INTEGER NOT NULL,
                    total_weight REAL NOT NULL,
                    calculated_at TEXT DEFAULT CURRENT_TIMESTAMP,

                    FOREIGN KEY (period_id)
                        REFERENCES assessment_periods(id)
                )
            """);

            // 8. Detail perhitungan ARAS
            statement.execute("""
                CREATE TABLE IF NOT EXISTS calculation_details (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    run_id INTEGER NOT NULL,
                    alternative_code TEXT NOT NULL,
                    criteria_code TEXT NOT NULL,
                    raw_value REAL NOT NULL,
                    transformed_value REAL NOT NULL,
                    normalized_value REAL NOT NULL,
                    weighted_value REAL NOT NULL,

                    FOREIGN KEY (run_id)
                        REFERENCES calculation_runs(id),

                    UNIQUE(run_id, alternative_code, criteria_code)
                )
            """);

            // 9. Hasil perangkingan
            statement.execute("""
                CREATE TABLE IF NOT EXISTS calculation_results (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    run_id INTEGER NOT NULL,
                    employee_id INTEGER NOT NULL,
                    si REAL NOT NULL,
                    ki REAL NOT NULL,
                    ranking INTEGER NOT NULL,

                    FOREIGN KEY (run_id)
                        REFERENCES calculation_runs(id),

                    FOREIGN KEY (employee_id)
                        REFERENCES employees(id),

                    UNIQUE(run_id, employee_id),
                    UNIQUE(run_id, ranking)
                )
            """);

            // Masukkan parameter awal
            seedCriteria(connection);
            seedSubcriteria(connection);

            System.out.println(
                    "Database dan tabel berhasil dibuat!"
            );

        } catch (SQLException e) {
            System.err.println(
                    "Gagal membuat database: " + e.getMessage()
            );
            e.printStackTrace();
        }
    }

    private static void seedCriteria(Connection connection)
            throws SQLException {

        String sql = """
        INSERT INTO criteria
        (code, name, type, weight, data_source)
        VALUES (?, ?, ?, ?, ?)
        ON CONFLICT(code) DO UPDATE SET
            name = excluded.name,
            type = excluded.type,
            weight = excluded.weight,
            data_source = excluded.data_source
        """;

        Object[][] data = {
                {"C1", "Absensi", "Benefit", 0.457, "Rekap Absensi"},
                {"C2", "Kemampuan Teknis", "Benefit", 0.257, "Penilaian Lurah"},
                {"C3", "Kedisiplinan", "Benefit", 0.156, "Pola Datang dan Pulang"},
                {"C4", "Kualitas Pelayanan", "Benefit", 0.090, "Penilaian Kerja Sama Tim"},
                {"C5", "Kerjasama Tim", "Benefit", 0.040, "Penilaian Kemampuan Teknis"}
        };

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            for (Object[] row : data) {
                ps.setString(1, (String) row[0]);
                ps.setString(2, (String) row[1]);
                ps.setString(3, (String) row[2]);
                ps.setDouble(4, (double) row[3]);
                ps.setString(5, (String) row[4]);
                ps.executeUpdate();
            }
        }
    }

    private static void seedSubcriteria(Connection connection)
            throws SQLException {

        Object[][] ratingData = {
                {"Sangat Baik", null, null, 5.0},
                {"Baik", null, null, 4.0},
                {"Cukup", null, null, 3.0},
                {"Kurang", null, null, 2.0},
                {"Sangat Kurang", null, null, 1.0}
        };

        insertSubcriteria(connection, "C2", ratingData);
        insertSubcriteria(connection, "C4", ratingData);
        insertSubcriteria(connection, "C5", ratingData);

        Object[][] disciplineData = {
                {"Datang dan pulang sesuai jam kerja", null, null, 4.0},
                {"Datang awal dan pulang cepat", null, null, 3.0},
                {"Datang telat pulang sesuai jadwal", null, null, 2.0},
                {"Datang telat pulang cepat", null, null, 1.0}
        };

        insertSubcriteria(connection, "C3", disciplineData);
    }

    private static void insertSubcriteria(
            Connection connection,
            String criteriaCode,
            Object[][] data
    ) throws SQLException {

        String sql = """
        INSERT INTO subcriteria
        (criteria_id, label, min_value, max_value, numeric_value)
        VALUES (
            (SELECT id FROM criteria WHERE code = ?),
            ?, ?, ?, ?
        )
        ON CONFLICT(criteria_id, label) DO UPDATE SET
            min_value = excluded.min_value,
            max_value = excluded.max_value,
            numeric_value = excluded.numeric_value
        """;

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            for (Object[] row : data) {
                ps.setString(1, criteriaCode);
                ps.setString(2, (String) row[0]);

                if (row[1] == null) {
                    ps.setNull(3, java.sql.Types.REAL);
                } else {
                    ps.setDouble(3, ((Number) row[1]).doubleValue());
                }

                if (row[2] == null) {
                    ps.setNull(4, java.sql.Types.REAL);
                } else {
                    ps.setDouble(4, ((Number) row[2]).doubleValue());
                }

                ps.setDouble(5, ((Number) row[3]).doubleValue());
                ps.executeUpdate();
            }
        }
    }
}
