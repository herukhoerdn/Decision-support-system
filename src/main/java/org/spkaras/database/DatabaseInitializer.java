package org.spkaras.database;

import org.spkaras.config.DatabaseConfig;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseInitializer {

    public static void initialize() {

        try (Connection connection = DatabaseConfig.getConnection();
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

            // 3. Kriteria dan bobot ROC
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

            // 5. Rekap absensi per pegawai dan periode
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

            // 6. Detail absensi harian
            // H = Hadir, T = Terlambat, I = Izin,
            // S = Sakit, TH = Tidak Hadir
            statement.execute("""
                CREATE TABLE IF NOT EXISTS daily_attendance_records (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    employee_id INTEGER NOT NULL,
                    period_id INTEGER NOT NULL,
                    attendance_date TEXT NOT NULL,
                    attendance_status TEXT NOT NULL
                        CHECK(attendance_status IN ('H', 'T', 'I', 'S', 'TH')),

                    FOREIGN KEY (employee_id)
                        REFERENCES employees(id),

                    FOREIGN KEY (period_id)
                        REFERENCES assessment_periods(id),

                    UNIQUE(employee_id, period_id, attendance_date)
                )
            """);

            // 7. Penilaian akhir per kriteria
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

            // 8. Detail penilaian kemampuan teknis (C2)
            statement.execute("""
                CREATE TABLE IF NOT EXISTS technical_skill_assessments (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    employee_id INTEGER NOT NULL,
                    period_id INTEGER NOT NULL,
                    aspect_code TEXT NOT NULL
                        CHECK(aspect_code IN (
                            'COMPUTER_OFFICE',
                            'LETTER_ADMIN',
                            'ADMINISTRATION',
                            'DATA_REPORT'
                        )),
                    predicate TEXT NOT NULL,
                    numeric_value REAL NOT NULL,

                    FOREIGN KEY (employee_id)
                        REFERENCES employees(id),

                    FOREIGN KEY (period_id)
                        REFERENCES assessment_periods(id),

                    UNIQUE(employee_id, period_id, aspect_code)
                )
            """);

            // 9. Master kegiatan kerja sama tim (C5)
            statement.execute("""
                CREATE TABLE IF NOT EXISTS teamwork_events (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    period_id INTEGER NOT NULL,
                    event_code TEXT NOT NULL,
                    event_name TEXT NOT NULL,
                    event_date TEXT NOT NULL,

                    FOREIGN KEY (period_id)
                        REFERENCES assessment_periods(id),

                    UNIQUE(period_id, event_code)
                )
            """);

            // 10. Detail kehadiran kegiatan kerja sama tim
            statement.execute("""
                CREATE TABLE IF NOT EXISTS teamwork_attendance (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    employee_id INTEGER NOT NULL,
                    event_id INTEGER NOT NULL,
                    attendance_status TEXT NOT NULL
                        CHECK(attendance_status IN ('Hadir', 'Tidak Hadir')),

                    FOREIGN KEY (employee_id)
                        REFERENCES employees(id),

                    FOREIGN KEY (event_id)
                        REFERENCES teamwork_events(id),

                    UNIQUE(employee_id, event_id)
                )
            """);

            // 11. Riwayat perhitungan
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

            // 12. Detail perhitungan ARAS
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

            // 13. Hasil perangkingan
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

            // Index untuk mempercepat pencarian data
            statement.execute("""
                CREATE INDEX IF NOT EXISTS idx_daily_attendance_period
                ON daily_attendance_records(period_id, employee_id)
            """);

            statement.execute("""
                CREATE INDEX IF NOT EXISTS idx_teamwork_event_period
                ON teamwork_events(period_id)
            """);

            // Foreign key tetap aktif di setiap koneksi melalui DatabaseConfig.getConnection()
            // Seed data awal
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
    // Seed kriteria dan bobot ROC sesuai workbook Excel (total = 1.000)
    private static void seedCriteria(Connection connection)
            throws SQLException {

        String insertSql = """
            INSERT INTO criteria
                (code, name, type, weight, data_source)
            VALUES (?, ?, ?, ?, ?)
            ON CONFLICT(code) DO NOTHING
        """;

        // Migrasi aman dari bobot ROC desimal panjang lama ke bobot acuan Excel
        String migrateLegacyRocSql = """
            UPDATE criteria
            SET weight = ?
            WHERE code = ?
              AND ABS(weight - ?) < 0.00001
        """;

        Object[][] data = {
                {"C1", "Absensi", "Benefit",
                        0.457, "Rekap Absensi Harian", 0.4566666667},
                {"C2", "Kemampuan Teknis", "Benefit",
                        0.257, "Penilaian Keterampilan Teknis", 0.2566666667},
                {"C3", "Kedisiplinan", "Benefit",
                        0.156, "Penilaian Kedisiplinan", 0.1566666667},
                {"C4", "Kualitas Pelayanan", "Benefit",
                        0.090, "Penilaian Kualitas Pelayanan", 0.0900000000},
                {"C5", "Kerja Sama Tim", "Benefit",
                        0.040, "Kehadiran Kegiatan Sosial", 0.0400000000}
        };

        try (PreparedStatement insertPs = connection.prepareStatement(insertSql);
             PreparedStatement migratePs = connection.prepareStatement(migrateLegacyRocSql)) {

            for (Object[] row : data) {
                insertPs.setString(1, (String) row[0]);
                insertPs.setString(2, (String) row[1]);
                insertPs.setString(3, (String) row[2]);
                insertPs.setDouble(4, (double) row[3]);
                insertPs.setString(5, (String) row[4]);
                insertPs.executeUpdate();

                migratePs.setDouble(1, (double) row[3]);
                migratePs.setString(2, (String) row[0]);
                migratePs.setDouble(3, (double) row[5]);
                migratePs.executeUpdate();
            }
        }
    }
    // Seed sub kriteria tanpa menghapus data yang sudah ada
    private static void seedSubcriteria(Connection connection)
            throws SQLException {

        // C2 dan C4: skala predikat 1-5
        Object[][] ratingData = {
                {"Sangat Kurang", null, null, 1.0},
                {"Kurang", null, null, 2.0},
                {"Cukup", null, null, 3.0},
                {"Baik", null, null, 4.0},
                {"Sangat Baik", null, null, 5.0}
        };

        insertSubcriteria(connection, "C2", ratingData);
        insertSubcriteria(connection, "C4", ratingData);

        // C3: kedisiplinan
        Object[][] disciplineData = {
                {"Datang telat pulang cepat", null, null, 1.0},
                {"Datang telat pulang sesuai jadwal", null, null, 2.0},
                {"Datang awal dan pulang cepat", null, null, 3.0},
                {"Datang dan pulang sesuai jam kerja", null, null, 4.0}
        };

        insertSubcriteria(connection, "C3", disciplineData);

        // C5: jumlah kehadiran kegiatan kerja sama tim
        Object[][] teamworkData = {
                {"0 Kali Hadir", null, null, 1.0},
                {"1 Kali Hadir", null, null, 2.0},
                {"2 Kali Hadir", null, null, 3.0},
                {"3 Kali Hadir", null, null, 4.0},
                {"4 Kali Hadir", null, null, 5.0}
        };

        insertSubcriteria(connection, "C5", teamworkData);
    }

    private static void insertSubcriteria(Connection connection, String criteriaCode, Object[][] data) throws SQLException {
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
                    ps.setDouble(
                            3, ((Number) row[1]).doubleValue()
                    );
                }
                if (row[2] == null) {
                    ps.setNull(4, java.sql.Types.REAL);
                } else {
                    ps.setDouble(
                            4, ((Number) row[2]).doubleValue()
                    );
                }
                ps.setDouble(
                        5, ((Number) row[3]).doubleValue()
                );
                ps.executeUpdate();
            }
        }
    }
}
