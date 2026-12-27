package org.spkaras.repository;

import org.spkaras.config.DatabaseConfig;
import org.spkaras.model.TechnicalSkillAssessment;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class TechnicalSkillAssessmentRepository {

    public void save(TechnicalSkillAssessment assessment)
            throws SQLException {

        String sql = """
            INSERT INTO technical_skill_assessments
            (employee_id, period_id, aspect_code, predicate, numeric_value)
            VALUES (?, ?, ?, ?, ?)
            ON CONFLICT(employee_id, period_id, aspect_code)
            DO UPDATE SET
                predicate = excluded.predicate,
                numeric_value = excluded.numeric_value
        """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {

            ps.setInt(1, assessment.getEmployeeId());
            ps.setInt(2, assessment.getPeriodId());
            ps.setString(3, assessment.getAspectCode());
            ps.setString(4, assessment.getPredicate());
            ps.setDouble(5, assessment.getNumericValue());

            ps.executeUpdate();
        }
    }

    public List<TechnicalSkillAssessment> findByEmployeeAndPeriod(
            int employeeId,
            int periodId
    ) throws SQLException {

        String sql = """
            SELECT *
            FROM technical_skill_assessments
            WHERE employee_id = ?
              AND period_id = ?
            ORDER BY aspect_code
        """;

        List<TechnicalSkillAssessment> results = new ArrayList<>();

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {

            ps.setInt(1, employeeId);
            ps.setInt(2, periodId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(new TechnicalSkillAssessment(
                            rs.getInt("id"),
                            rs.getInt("employee_id"),
                            rs.getInt("period_id"),
                            rs.getString("aspect_code"),
                            rs.getString("predicate"),
                            rs.getDouble("numeric_value")
                    ));
                }
            }
        }

        return results;
    }

    public List<TechnicalSkillAssessment> findByPeriod(int periodId)
            throws SQLException {

        String sql = """
            SELECT *
            FROM technical_skill_assessments
            WHERE period_id = ?
            ORDER BY employee_id, aspect_code
        """;

        List<TechnicalSkillAssessment> results = new ArrayList<>();

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {

            ps.setInt(1, periodId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(new TechnicalSkillAssessment(
                            rs.getInt("id"),
                            rs.getInt("employee_id"),
                            rs.getInt("period_id"),
                            rs.getString("aspect_code"),
                            rs.getString("predicate"),
                            rs.getDouble("numeric_value")
                    ));
                }
            }
        }

        return results;
    }

    public void deleteById(int id) throws SQLException {
        String sql = "DELETE FROM technical_skill_assessments WHERE id = ?";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }
}
