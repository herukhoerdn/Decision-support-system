package org.spkaras.repository;

import org.spkaras.config.DatabaseConfig;
import org.spkaras.model.Subcriteria;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class SubcriteriaRepository {

    // Mengambil seluruh data subkriteria
    public List<Subcriteria> findAll() throws SQLException {
        List<Subcriteria> subcriteriaList = new ArrayList<>();

        String sql = """
                SELECT id, criteria_id, label,
                       min_value, max_value, numeric_value
                FROM subcriteria
                ORDER BY criteria_id, id
                """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                double min = resultSet.getDouble("min_value");
                Double minValue = resultSet.wasNull() ? null : min;

                double max = resultSet.getDouble("max_value");
                Double maxValue = resultSet.wasNull() ? null : max;

                Subcriteria subcriteria = new Subcriteria(
                        resultSet.getInt("id"),
                        resultSet.getInt("criteria_id"),
                        resultSet.getString("label"),
                        minValue,
                        maxValue,
                        resultSet.getDouble("numeric_value")
                );

                subcriteriaList.add(subcriteria);
            }
        }

        return subcriteriaList;
    }

    public List<Subcriteria> findByCriteriaId(int criteriaId)
            throws SQLException {

        List<Subcriteria> subcriteriaList = new ArrayList<>();

        String sql = """
                SELECT id, criteria_id, label,
                       min_value, max_value, numeric_value
                FROM subcriteria
                WHERE criteria_id = ?
                ORDER BY id
                """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, criteriaId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    double min = resultSet.getDouble("min_value");
                    Double minValue = resultSet.wasNull() ? null : min;

                    double max = resultSet.getDouble("max_value");
                    Double maxValue = resultSet.wasNull() ? null : max;

                    subcriteriaList.add(new Subcriteria(
                            resultSet.getInt("id"),
                            resultSet.getInt("criteria_id"),
                            resultSet.getString("label"),
                            minValue,
                            maxValue,
                            resultSet.getDouble("numeric_value")
                    ));
                }
            }
        }

        return subcriteriaList;
    }

    // Memperbarui data subkriteria
    public void update(Subcriteria subcriteria) throws SQLException {
        String sql = """
                UPDATE subcriteria
                SET label = ?,
                    min_value = ?,
                    max_value = ?,
                    numeric_value = ?
                WHERE id = ?
                """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, subcriteria.getLabel());

            if (subcriteria.getMinValue() == null) {
                statement.setNull(2, java.sql.Types.REAL);
            } else {
                statement.setDouble(2, subcriteria.getMinValue());
            }

            if (subcriteria.getMaxValue() == null) {
                statement.setNull(3, java.sql.Types.REAL);
            } else {
                statement.setDouble(3, subcriteria.getMaxValue());
            }

            statement.setDouble(4, subcriteria.getNumericValue());
            statement.setInt(5, subcriteria.getId());

            statement.executeUpdate();
        }
    }

    public void save(Subcriteria subcriteria) throws SQLException {
        String sql = """
                INSERT INTO subcriteria (criteria_id, label, min_value, max_value, numeric_value)
                VALUES (?, ?, ?, ?, ?)
                ON CONFLICT(criteria_id, label) DO UPDATE SET
                    min_value = excluded.min_value,
                    max_value = excluded.max_value,
                    numeric_value = excluded.numeric_value
                """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, subcriteria.getCriteriaId());
            statement.setString(2, subcriteria.getLabel());
            if (subcriteria.getMinValue() == null) {
                statement.setNull(3, java.sql.Types.REAL);
            } else {
                statement.setDouble(3, subcriteria.getMinValue());
            }
            if (subcriteria.getMaxValue() == null) {
                statement.setNull(4, java.sql.Types.REAL);
            } else {
                statement.setDouble(4, subcriteria.getMaxValue());
            }
            statement.setDouble(5, subcriteria.getNumericValue());
            statement.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        String sql = "DELETE FROM subcriteria WHERE id = ?";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            statement.executeUpdate();
        }
    }
}
