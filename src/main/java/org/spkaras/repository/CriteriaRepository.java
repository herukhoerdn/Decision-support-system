package org.spkaras.repository;

import org.spkaras.config.DatabaseConfig;
import org.spkaras.model.Criteria;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CriteriaRepository {

    // Mengambil seluruh data kriteria
    public List<Criteria> findAll() throws SQLException {
        List<Criteria> criteriaList = new ArrayList<>();

        String sql = """
                SELECT id, code, name, type, weight, data_source
                FROM criteria
                ORDER BY code
                """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                Criteria criteria = new Criteria(
                        resultSet.getInt("id"),
                        resultSet.getString("code"),
                        resultSet.getString("name"),
                        resultSet.getString("type"),
                        resultSet.getDouble("weight"),
                        resultSet.getString("data_source")
                );

                criteriaList.add(criteria);
            }
        }

        return criteriaList;
    }

    // Memperbarui data kriteria
    public void update(Criteria criteria) throws SQLException {
        String sql = """
                UPDATE criteria
                SET name = ?,
                    type = ?,
                    weight = ?,
                    data_source = ?
                WHERE id = ?
                """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, criteria.getName());
            statement.setString(2, criteria.getType());
            statement.setDouble(3, criteria.getWeight());
            statement.setString(4, criteria.getDataSource());
            statement.setInt(5, criteria.getId());

            statement.executeUpdate();
        }
    }

    public Criteria findByCode(String code) throws SQLException {
        String sql = """
                SELECT id, code, name, type, weight, data_source
                FROM criteria
                WHERE code = ?
                """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, code);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return new Criteria(
                            rs.getInt("id"),
                            rs.getString("code"),
                            rs.getString("name"),
                            rs.getString("type"),
                            rs.getDouble("weight"),
                            rs.getString("data_source")
                    );
                }
            }
        }
        return null;
    }
}
