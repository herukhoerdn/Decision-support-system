package org.spkaras.repository;

import org.spkaras.config.DatabaseConfig;
import org.spkaras.model.PerformanceAssessment;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PerformanceAssessmentRepository {

    // Menyimpan penilaian baru
    public void save(PerformanceAssessment assessment)
            throws SQLException {

        String sql = """
                INSERT INTO performance_assessments
                (employee_id, period_id, criteria_id, predicate, numeric_value)
                VALUES (?, ?, ?, ?, ?)
                """;

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            setParameters(stmt, assessment);
            stmt.executeUpdate();
        }
    }

    // Memperbarui penilaian yang sudah ada
    public void update(PerformanceAssessment assessment)
            throws SQLException {

        String sql = """
                UPDATE performance_assessments
                SET predicate = ?, numeric_value = ?
                WHERE employee_id = ?
                AND period_id = ?
                AND criteria_id = ?
                """;

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, assessment.getPredicate());
            stmt.setDouble(2, assessment.getNumericValue());
            stmt.setInt(3, assessment.getEmployeeId());
            stmt.setInt(4, assessment.getPeriodId());
            stmt.setInt(5, assessment.getCriteriaId());

            stmt.executeUpdate();
        }
    }

    // Mengambil semua penilaian
    public List<PerformanceAssessment> findAll()
            throws SQLException {

        List<PerformanceAssessment> assessments =
                new ArrayList<>();

        String sql = """
                SELECT id, employee_id, period_id, criteria_id,
                       predicate, numeric_value
                FROM performance_assessments
                ORDER BY employee_id, criteria_id
                """;

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                assessments.add(mapResult(rs));
            }
        }

        return assessments;
    }

    // Mengambil penilaian berdasarkan pegawai dan periode
    public List<PerformanceAssessment> findByEmployeeAndPeriod(
            int employeeId, int periodId
    ) throws SQLException {

        List<PerformanceAssessment> assessments =
                new ArrayList<>();

        String sql = """
                SELECT id, employee_id, period_id, criteria_id,
                       predicate, numeric_value
                FROM performance_assessments
                WHERE employee_id = ?
                AND period_id = ?
                ORDER BY criteria_id
                """;

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, employeeId);
            stmt.setInt(2, periodId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    assessments.add(mapResult(rs));
                }
            }
        }

        return assessments;
    }

    public List<PerformanceAssessment> findByPeriod(int periodId) throws SQLException {
        List<PerformanceAssessment> assessments = new ArrayList<>();
        String sql = """
                SELECT id, employee_id, period_id, criteria_id,
                       predicate, numeric_value
                FROM performance_assessments
                WHERE period_id = ?
                ORDER BY employee_id, criteria_id
                """;

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, periodId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    assessments.add(mapResult(rs));
                }
            }
        }
        return assessments;
    }

    public void upsert(PerformanceAssessment assessment) throws SQLException {
        String sql = """
                INSERT INTO performance_assessments
                (employee_id, period_id, criteria_id, predicate, numeric_value)
                VALUES (?, ?, ?, ?, ?)
                ON CONFLICT(employee_id, period_id, criteria_id) DO UPDATE SET
                    predicate = excluded.predicate,
                    numeric_value = excluded.numeric_value
                """;

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            setParameters(stmt, assessment);
            stmt.executeUpdate();
        }
    }

    public void deleteById(int id) throws SQLException {
        String sql = "DELETE FROM performance_assessments WHERE id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            stmt.executeUpdate();
        }
    }

    private void setParameters(PreparedStatement stmt, PerformanceAssessment assessment) throws SQLException {

        stmt.setInt(1, assessment.getEmployeeId());
        stmt.setInt(2, assessment.getPeriodId());
        stmt.setInt(3, assessment.getCriteriaId());
        stmt.setString(4, assessment.getPredicate());
        stmt.setDouble(5, assessment.getNumericValue());
    }

    private PerformanceAssessment mapResult(ResultSet rs)
            throws SQLException {

        return new PerformanceAssessment(
                rs.getInt("id"),
                rs.getInt("employee_id"),
                rs.getInt("period_id"),
                rs.getInt("criteria_id"),
                rs.getString("predicate"),
                rs.getDouble("numeric_value")
        );
    }
}
