package org.spkaras.repository;

import org.spkaras.config.DatabaseConfig;
import org.spkaras.model.DailyAttendance;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class DailyAttendanceRepository {

    public void save(DailyAttendance attendance) throws SQLException {
        String sql = """
                INSERT INTO daily_attendance_records (
                    employee_id, period_id, attendance_date, attendance_status
                ) VALUES (?, ?, ?, ?)
                """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            setParameters(statement, attendance);
            statement.executeUpdate();
        }
    }

    public void update(DailyAttendance attendance) throws SQLException {
        String sql = """
                UPDATE daily_attendance_records
                SET attendance_status = ?
                WHERE employee_id = ?
                  AND period_id = ?
                  AND attendance_date = ?
                """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, attendance.getAttendanceStatus());
            statement.setInt(2, attendance.getEmployeeId());
            statement.setInt(3, attendance.getPeriodId());
            statement.setString(4, attendance.getAttendanceDate().toString());

            statement.executeUpdate();
        }
    }

    public List<DailyAttendance> findAll() throws SQLException {
        List<DailyAttendance> records = new ArrayList<>();

        String sql = """
                SELECT *
                FROM daily_attendance_records
                ORDER BY attendance_date, employee_id
                """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                records.add(mapResult(resultSet));
            }
        }

        return records;
    }

    public List<DailyAttendance> findByPeriod(int periodId)
            throws SQLException {

        List<DailyAttendance> records = new ArrayList<>();

        String sql = """
                SELECT *
                FROM daily_attendance_records
                WHERE period_id = ?
                ORDER BY attendance_date, employee_id
                """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, periodId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    records.add(mapResult(resultSet));
                }
            }
        }

        return records;
    }

    public List<DailyAttendance> findByEmployeeAndPeriod(
            int employeeId, int periodId) throws SQLException {

        List<DailyAttendance> records = new ArrayList<>();

        String sql = """
                SELECT *
                FROM daily_attendance_records
                WHERE employee_id = ? AND period_id = ?
                ORDER BY attendance_date
                """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, employeeId);
            statement.setInt(2, periodId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    records.add(mapResult(resultSet));
                }
            }
        }

        return records;
    }

    private void setParameters(
            PreparedStatement statement,
            DailyAttendance attendance) throws SQLException {

        statement.setInt(1, attendance.getEmployeeId());
        statement.setInt(2, attendance.getPeriodId());
        statement.setString(3, attendance.getAttendanceDate().toString());
        statement.setString(4, attendance.getAttendanceStatus());
    }

    private DailyAttendance mapResult(ResultSet resultSet) throws SQLException {

        String dateValue = resultSet.getString("attendance_date");

        LocalDate attendanceDate;

        try {
            if (dateValue.matches("\\d+")) {
                long timestamp = Long.parseLong(dateValue);

                attendanceDate = java.time.Instant
                        .ofEpochSecond(timestamp)
                        .atZone(java.time.ZoneId.of("Asia/Jakarta"))
                        .toLocalDate();

            } else {
                attendanceDate = LocalDate.parse(
                        dateValue.substring(0, 10)
                );
            }

        } catch (Exception e) {
            throw new SQLException(
                    "Format tanggal absensi tidak valid: " + dateValue,
                    e
            );
        }
        return new DailyAttendance(
                resultSet.getInt("id"),
                resultSet.getInt("employee_id"),
                resultSet.getInt("period_id"),
                attendanceDate,
                resultSet.getString("attendance_status")
        );
    }
    public void deleteById(int id) throws SQLException {
        String sql = """
            DELETE FROM daily_attendance_records
            WHERE id = ?
            """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, id);
            statement.executeUpdate();
        }
    }

    public void upsert(DailyAttendance attendance) throws SQLException {
        String sql = """
                INSERT INTO daily_attendance_records (
                    employee_id, period_id, attendance_date, attendance_status
                ) VALUES (?, ?, ?, ?)
                ON CONFLICT(employee_id, period_id, attendance_date) DO UPDATE SET
                    attendance_status = excluded.attendance_status
                """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            setParameters(statement, attendance);
            statement.executeUpdate();
        }
    }
}
