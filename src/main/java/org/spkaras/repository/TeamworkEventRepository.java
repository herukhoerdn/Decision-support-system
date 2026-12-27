package org.spkaras.repository;

import org.spkaras.config.DatabaseConfig;
import org.spkaras.model.TeamworkEvent;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class TeamworkEventRepository {

    public void save(TeamworkEvent event) throws SQLException {
        String sql = """
                INSERT INTO teamwork_events (
                    period_id, event_code, event_name, event_date
                ) VALUES (?, ?, ?, ?)
                """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            setParameters(statement, event);
            statement.executeUpdate();
        }
    }

    public void update(TeamworkEvent event) throws SQLException {
        String sql = """
                UPDATE teamwork_events
                SET event_code = ?, event_name = ?, event_date = ?
                WHERE id = ?
                """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, event.getEventCode());
            statement.setString(2, event.getEventName());
            statement.setString(3, event.getEventDate().toString());
            statement.setInt(4, event.getId());

            statement.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        String sql = "DELETE FROM teamwork_events WHERE id = ?";

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, id);
            statement.executeUpdate();
        }
    }

    public List<TeamworkEvent> findAll() throws SQLException {
        List<TeamworkEvent> events = new ArrayList<>();

        String sql = """
                SELECT *
                FROM teamwork_events
                ORDER BY period_id, event_date, id
                """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                events.add(mapResult(resultSet));
            }
        }

        return events;
    }

    public List<TeamworkEvent> findByPeriod(int periodId)
            throws SQLException {

        List<TeamworkEvent> events = new ArrayList<>();

        String sql = """
                SELECT *
                FROM teamwork_events
                WHERE period_id = ?
                ORDER BY event_date, id
                """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, periodId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    events.add(mapResult(resultSet));
                }
            }
        }

        return events;
    }

    private void setParameters(
            PreparedStatement statement,
            TeamworkEvent event) throws SQLException {

        statement.setInt(1, event.getPeriodId());
        statement.setString(2, event.getEventCode());
        statement.setString(3, event.getEventName());
        statement.setString(4, event.getEventDate().toString());
    }

    private TeamworkEvent mapResult(ResultSet resultSet)
            throws SQLException {

        String dateValue = resultSet.getString("event_date");
        java.time.LocalDate eventDate;
        if (dateValue.matches("\\d+")) {
            long ms = Long.parseLong(dateValue);
            eventDate = java.time.Instant.ofEpochMilli(ms > 1_000_000_000_000L ? ms : ms * 1000L)
                    .atZone(java.time.ZoneId.of("Asia/Jakarta"))
                    .toLocalDate();
        } else {
            eventDate = java.time.LocalDate.parse(dateValue.substring(0, 10));
        }

        return new TeamworkEvent(
                resultSet.getInt("id"),
                resultSet.getInt("period_id"),
                resultSet.getString("event_code"),
                resultSet.getString("event_name"),
                eventDate
        );
    }

    public TeamworkEvent findByPeriodAndCode(int periodId, String eventCode) throws SQLException {
        String sql = """
                SELECT *
                FROM teamwork_events
                WHERE period_id = ? AND event_code = ?
                """;
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, periodId);
            statement.setString(2, eventCode);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return mapResult(rs);
                }
            }
        }
        return null;
    }
}
