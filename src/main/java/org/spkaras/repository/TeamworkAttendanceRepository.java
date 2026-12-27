package org.spkaras.repository;

import org.spkaras.config.DatabaseConfig;
import org.spkaras.model.TeamworkAttendance;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class TeamworkAttendanceRepository {

    public void save(TeamworkAttendance attendance) throws SQLException {
        String sql = """
                INSERT INTO teamwork_attendance (
                    employee_id, event_id, attendance_status
                ) VALUES (?, ?, ?)
                """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            setParameters(statement, attendance);
            statement.executeUpdate();
        }
    }

    public void update(TeamworkAttendance attendance) throws SQLException {
        String sql = """
                UPDATE teamwork_attendance
                SET attendance_status = ?
                WHERE employee_id = ? AND event_id = ?
                """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, attendance.getAttendanceStatus());
            statement.setInt(2, attendance.getEmployeeId());
            statement.setInt(3, attendance.getEventId());

            statement.executeUpdate();
        }
    }

    public List<TeamworkAttendance> findAll() throws SQLException {
        List<TeamworkAttendance> records = new ArrayList<>();

        String sql = """
                SELECT *
                FROM teamwork_attendance
                ORDER BY event_id, employee_id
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

    public List<TeamworkAttendance> findByEvent(int eventId)
            throws SQLException {

        List<TeamworkAttendance> records = new ArrayList<>();

        String sql = """
                SELECT *
                FROM teamwork_attendance
                WHERE event_id = ?
                ORDER BY employee_id
                """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, eventId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    records.add(mapResult(resultSet));
                }
            }
        }

        return records;
    }

    public List<TeamworkAttendance> findByEmployee(int employeeId)
            throws SQLException {

        List<TeamworkAttendance> records = new ArrayList<>();

        String sql = """
                SELECT *
                FROM teamwork_attendance
                WHERE employee_id = ?
                ORDER BY event_id
                """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, employeeId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    records.add(mapResult(resultSet));
                }
            }
        }

        return records;
    }

    public void upsert(TeamworkAttendance attendance) throws SQLException {
        String sql = """
                INSERT INTO teamwork_attendance (
                    employee_id, event_id, attendance_status
                ) VALUES (?, ?, ?)
                ON CONFLICT(employee_id, event_id) DO UPDATE SET
                    attendance_status = excluded.attendance_status
                """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            setParameters(statement, attendance);
            statement.executeUpdate();
        }
    }

    public List<TeamworkAttendance> findByPeriod(int periodId) throws SQLException {
        List<TeamworkAttendance> records = new ArrayList<>();
        String sql = """
                SELECT ta.*
                FROM teamwork_attendance ta
                JOIN teamwork_events te ON te.id = ta.event_id
                WHERE te.period_id = ?
                ORDER BY te.event_date, ta.event_id, ta.employee_id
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

    private void setParameters(
            PreparedStatement statement,
            TeamworkAttendance attendance) throws SQLException {

        statement.setInt(1, attendance.getEmployeeId());
        statement.setInt(2, attendance.getEventId());
        statement.setString(3, attendance.getAttendanceStatus());
    }

    private TeamworkAttendance mapResult(ResultSet resultSet)
            throws SQLException {

        return new TeamworkAttendance(
                resultSet.getInt("id"),
                resultSet.getInt("employee_id"),
                resultSet.getInt("event_id"),
                resultSet.getString("attendance_status")
        );
    }
}
