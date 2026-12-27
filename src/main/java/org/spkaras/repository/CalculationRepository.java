package org.spkaras.repository;

import org.spkaras.config.DatabaseConfig;
import org.spkaras.model.ArasResult;
import org.spkaras.model.CalculationDetail;
import org.spkaras.model.CalculationRun;

import java.sql.*;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class CalculationRepository {

    private static final DateTimeFormatter WIB_FORMAT =
            DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss 'WIB'");

    public int saveRun(
            int periodId,
            double totalWeight,
            List<CalculationDetail> details,
            List<ArasResult> results
    ) throws SQLException {

        String runSql = """
                INSERT INTO calculation_runs (period_id, total_weight, calculated_at)
                VALUES (?, ?, ?)
                """;

        String detailSql = """
                INSERT INTO calculation_details (
                    run_id, alternative_code, criteria_code,
                    raw_value, transformed_value, normalized_value, weighted_value
                )
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;

        String resultSql = """
                INSERT INTO calculation_results (
                    run_id, employee_id, si, ki, ranking
                )
                VALUES (?, ?, ?, ?, ?)
                """;

        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int runId;
                try (PreparedStatement runPs = conn.prepareStatement(runSql, Statement.RETURN_GENERATED_KEYS)) {
                    String nowWib = ZonedDateTime.now(ZoneId.of("Asia/Jakarta")).format(WIB_FORMAT);
                    runPs.setInt(1, periodId);
                    runPs.setDouble(2, totalWeight);
                    runPs.setString(3, nowWib);
                    runPs.executeUpdate();
                    try (ResultSet keys = runPs.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Gagal mendapatkan ID calculation_runs.");
                        }
                        runId = keys.getInt(1);
                    }
                }

                try (PreparedStatement detailPs = conn.prepareStatement(detailSql)) {
                    for (CalculationDetail d : details) {
                        detailPs.setInt(1, runId);
                        detailPs.setString(2, d.getAlternativeCode());
                        detailPs.setString(3, d.getCriteriaCode());
                        detailPs.setDouble(4, d.getRawValue());
                        detailPs.setDouble(5, d.getTransformedValue());
                        detailPs.setDouble(6, d.getNormalizedValue());
                        detailPs.setDouble(7, d.getWeightedValue());
                        detailPs.addBatch();
                    }
                    detailPs.executeBatch();
                }

                try (PreparedStatement resultPs = conn.prepareStatement(resultSql)) {
                    for (ArasResult r : results) {
                        resultPs.setInt(1, runId);
                        resultPs.setInt(2, r.getEmployeeId());
                        resultPs.setDouble(3, r.getSi());
                        resultPs.setDouble(4, r.getKi());
                        resultPs.setInt(5, r.getRanking());
                        resultPs.addBatch();
                    }
                    resultPs.executeBatch();
                }

                conn.commit();
                return runId;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public List<CalculationRun> findAllRuns() throws SQLException {
        List<CalculationRun> runs = new ArrayList<>();
        String sql = """
                SELECT r.id, r.period_id, p.period_name, r.total_weight, r.calculated_at
                FROM calculation_runs r
                JOIN assessment_periods p ON p.id = r.period_id
                ORDER BY r.id DESC
                """;

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                runs.add(new CalculationRun(
                        rs.getInt("id"),
                        rs.getInt("period_id"),
                        rs.getString("period_name"),
                        rs.getDouble("total_weight"),
                        rs.getString("calculated_at")
                ));
            }
        }
        return runs;
    }

    public List<CalculationRun> findRunsByPeriod(int periodId) throws SQLException {
        List<CalculationRun> runs = new ArrayList<>();
        String sql = """
                SELECT r.id, r.period_id, p.period_name, r.total_weight, r.calculated_at
                FROM calculation_runs r
                JOIN assessment_periods p ON p.id = r.period_id
                WHERE r.period_id = ?
                ORDER BY r.id DESC
                """;

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, periodId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    runs.add(new CalculationRun(
                            rs.getInt("id"),
                            rs.getInt("period_id"),
                            rs.getString("period_name"),
                            rs.getDouble("total_weight"),
                            rs.getString("calculated_at")
                    ));
                }
            }
        }
        return runs;
    }

    public List<CalculationDetail> findDetailsByRun(int runId) throws SQLException {
        List<CalculationDetail> details = new ArrayList<>();
        String sql = """
                SELECT *
                FROM calculation_details
                WHERE run_id = ?
                ORDER BY CASE WHEN alternative_code = 'A0' THEN 0 ELSE 1 END,
                         alternative_code, criteria_code
                """;

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, runId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    details.add(new CalculationDetail(
                            rs.getInt("id"),
                            rs.getInt("run_id"),
                            rs.getString("alternative_code"),
                            rs.getString("criteria_code"),
                            rs.getDouble("raw_value"),
                            rs.getDouble("transformed_value"),
                            rs.getDouble("normalized_value"),
                            rs.getDouble("weighted_value")
                    ));
                }
            }
        }
        return details;
    }

    public List<ArasResult> findResultsByRun(int runId) throws SQLException {
        List<ArasResult> results = new ArrayList<>();
        String sql = """
                SELECT cr.employee_id, e.code, e.initials, cr.si, cr.ki, cr.ranking
                FROM calculation_results cr
                JOIN employees e ON e.id = cr.employee_id
                WHERE cr.run_id = ?
                ORDER BY cr.ranking ASC
                """;

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, runId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(new ArasResult(
                            rs.getInt("employee_id"),
                            rs.getString("code"),
                            rs.getString("initials"),
                            rs.getDouble("si"),
                            rs.getDouble("ki"),
                            rs.getInt("ranking")
                    ));
                }
            }
        }
        return results;
    }

    public void deleteRun(int runId) throws SQLException {
        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement d1 = conn.prepareStatement("DELETE FROM calculation_details WHERE run_id = ?");
                 PreparedStatement d2 = conn.prepareStatement("DELETE FROM calculation_results WHERE run_id = ?");
                 PreparedStatement d3 = conn.prepareStatement("DELETE FROM calculation_runs WHERE id = ?")) {
                d1.setInt(1, runId);
                d1.executeUpdate();
                d2.setInt(1, runId);
                d2.executeUpdate();
                d3.setInt(1, runId);
                d3.executeUpdate();
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }
}
