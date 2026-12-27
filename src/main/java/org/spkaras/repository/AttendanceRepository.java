package org.spkaras.repository;

import org.spkaras.config.DatabaseConfig;
import org.spkaras.model.AttendanceRecord;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class AttendanceRepository {

    // Menyimpan data absensi baru
    public void save(AttendanceRecord attendance) throws SQLException {
        String sql = """
                INSERT INTO attendance_records (
                    employee_id,
                    period_id,
                    present_days,
                    sick_days,
                    permission_days,
                    absent_days,
                    late_count
                )
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            setParameters(statement, attendance);
            statement.executeUpdate();
        }
    }

    // Memperbarui data absensi
    public void update(AttendanceRecord attendance) throws SQLException {
        String sql = """
                UPDATE attendance_records
                SET present_days = ?,
                    sick_days = ?,
                    permission_days = ?,
                    absent_days = ?,
                    late_count = ?
                WHERE employee_id = ? AND period_id = ?
                """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, attendance.getPresentDays());
            statement.setInt(2, attendance.getSickDays());
            statement.setInt(3, attendance.getPermissionDays());
            statement.setInt(4, attendance.getAbsentDays());
            statement.setInt(5, attendance.getLateCount());
            statement.setInt(6, attendance.getEmployeeId());
            statement.setInt(7, attendance.getPeriodId());

            statement.executeUpdate();
        }
    }

    // Mengambil seluruh data absensi
    public List<AttendanceRecord> findAll() throws SQLException {
        List<AttendanceRecord> records = new ArrayList<>();

        String sql = """
                SELECT *
                FROM attendance_records
                ORDER BY id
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

    public AttendanceRecord findByEmployeeAndPeriod(
            int employeeId,
            int periodId
    ) throws SQLException {

        String sql = """
                SELECT *
                FROM attendance_records
                WHERE employee_id = ? AND period_id = ?
                """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, employeeId);
            statement.setInt(2, periodId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapResult(resultSet);
                }
            }
        }

        return null;
    }

    public List<AttendanceRecord> findByPeriod(int periodId) throws SQLException {
        List<AttendanceRecord> records = new ArrayList<>();
        String sql = """
                SELECT *
                FROM attendance_records
                WHERE period_id = ?
                ORDER BY employee_id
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

    public void upsert(AttendanceRecord attendance) throws SQLException {
        String sql = """
                INSERT INTO attendance_records (
                    employee_id, period_id, present_days, sick_days,
                    permission_days, absent_days, late_count
                )
                VALUES (?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT(employee_id, period_id) DO UPDATE SET
                    present_days = excluded.present_days,
                    sick_days = excluded.sick_days,
                    permission_days = excluded.permission_days,
                    absent_days = excluded.absent_days,
                    late_count = excluded.late_count
                """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            setParameters(statement, attendance);
            statement.executeUpdate();
        }
    }

    private void setParameters(
            PreparedStatement statement,
            AttendanceRecord attendance
    ) throws SQLException {

        statement.setInt(1, attendance.getEmployeeId());
        statement.setInt(2, attendance.getPeriodId());
        statement.setInt(3, attendance.getPresentDays());
        statement.setInt(4, attendance.getSickDays());
        statement.setInt(5, attendance.getPermissionDays());
        statement.setInt(6, attendance.getAbsentDays());
        statement.setInt(7, attendance.getLateCount());
    }

    private AttendanceRecord mapResult(ResultSet resultSet)
            throws SQLException {

        return new AttendanceRecord(
                resultSet.getInt("id"),
                resultSet.getInt("employee_id"),
                resultSet.getInt("period_id"),
                resultSet.getInt("present_days"),
                resultSet.getInt("sick_days"),
                resultSet.getInt("permission_days"),
                resultSet.getInt("absent_days"),
                resultSet.getInt("late_count")
        );
    }
}
