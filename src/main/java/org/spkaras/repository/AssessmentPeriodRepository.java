package org.spkaras.repository;

import org.spkaras.config.DatabaseConfig;
import org.spkaras.model.AssessmentPeriod;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AssessmentPeriodRepository {

    public void save(AssessmentPeriod period) throws SQLException {
        String sql = """
                INSERT INTO assessment_periods (period_name, working_days)
                VALUES (?, ?)
                """;

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, period.getPeriodName());
            stmt.setInt(2, period.getWorkingDays());
            stmt.executeUpdate();
        }
    }

    public List<AssessmentPeriod> findAll() throws SQLException {
        List<AssessmentPeriod> periods = new ArrayList<>();

        String sql = """
                SELECT id, period_name, working_days
                FROM assessment_periods
                ORDER BY id DESC
                """;

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                periods.add(new AssessmentPeriod(
                        rs.getInt("id"),
                        rs.getString("period_name"),
                        rs.getInt("working_days")
                ));
            }
        }

        return periods;
    }

    public AssessmentPeriod findById(int id) throws SQLException {
        String sql = """
                SELECT id, period_name, working_days
                FROM assessment_periods
                WHERE id = ?
                """;

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return new AssessmentPeriod(
                            rs.getInt("id"),
                            rs.getString("period_name"),
                            rs.getInt("working_days")
                    );
                }
            }
        }

        return null;
    }

    public void update(AssessmentPeriod period) throws SQLException {
        String sql = """
                UPDATE assessment_periods
                SET period_name = ?, working_days = ?
                WHERE id = ?
                """;

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, period.getPeriodName());
            stmt.setInt(2, period.getWorkingDays());
            stmt.setInt(3, period.getId());

            stmt.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        String sql = "DELETE FROM assessment_periods WHERE id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            stmt.executeUpdate();
        }
    }

    public AssessmentPeriod findByName(String name) throws SQLException {
        String sql = """
                SELECT id, period_name, working_days
                FROM assessment_periods
                WHERE LOWER(TRIM(period_name)) = LOWER(TRIM(?))
                LIMIT 1
                """;
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, name);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return new AssessmentPeriod(
                            rs.getInt("id"),
                            rs.getString("period_name"),
                            rs.getInt("working_days")
                    );
                }
            }
        }
        return null;
    }
}
