package org.spkaras.repository;

import org.spkaras.config.DatabaseConfig;
import org.spkaras.model.Employee;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class EmployeeRepository {

    // Menambahkan pegawai
    public void save(Employee employee) throws SQLException {

        String sql = """
            INSERT INTO employees
            (code, initials, position, employment_status)
            VALUES (?, ?, ?, ?)
        """;

        try (Connection connection =
                     DatabaseConfig.getConnection();
             PreparedStatement ps =
                     connection.prepareStatement(sql)) {

            ps.setString(1, employee.getCode());
            ps.setString(2, employee.getInitials());
            ps.setString(3, employee.getPosition());
            ps.setString(4, employee.getEmploymentStatus());

            ps.executeUpdate();
        }
    }

    // Mengambil seluruh data pegawai
    public List<Employee> findAll() throws SQLException {

        List<Employee> employees = new ArrayList<>();

        String sql = """
            SELECT * FROM employees
            ORDER BY code ASC
        """;

        try (Connection connection =
                     DatabaseConfig.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery(sql)) {

            while (rs.next()) {

                Employee employee = new Employee(
                        rs.getInt("id"),
                        rs.getString("code"),
                        rs.getString("initials"),
                        rs.getString("position"),
                        rs.getString("employment_status")
                );

                employees.add(employee);
            }
        }

        return employees;
    }

    // Menghapus pegawai
    public void delete(int id) throws SQLException {

        String sql = "DELETE FROM employees WHERE id = ?";

        try (Connection connection =
                     DatabaseConfig.getConnection();
             PreparedStatement ps =
                     connection.prepareStatement(sql)) {

            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }


    public void seedSimulationData() throws SQLException {

        String sql = """
        INSERT INTO employees
            (code, initials, position, employment_status)
        VALUES (?, ?, ?, ?)
        ON CONFLICT(code) DO UPDATE SET
            initials = excluded.initials,
            position = excluded.position,
            employment_status = excluded.employment_status
        """;

        String[][] employees = {
                {"A1", "H. Budi Heryadi, S.AN, MA.AP", "Pegawai", "Aktif"},
                {"A2", "Adi Nuryadi, SE", "Pegawai", "Aktif"},
                {"A3", "Agus Gunawan, SE", "Pegawai", "Aktif"},
                {"A4", "Wawan Hermawan, SM", "Pegawai", "Aktif"},
                {"A5", "Mia Purwanti, S.Pdi", "Pegawai", "Aktif"},
                {"A6", "Djulfahri", "Pegawai", "Aktif"},
                {"A7", "Ridho Budianto Anwari", "Pegawai", "Aktif"}
        };

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            for (String[] employee : employees) {
                statement.setString(1, employee[0]);
                statement.setString(2, employee[1]);
                statement.setString(3, employee[2]);
                statement.setString(4, employee[3]);
                statement.addBatch();
            }

            statement.executeBatch();
        }
    }

    public void update(Employee employee) throws SQLException {

        String sql = """
        UPDATE employees
        SET code = ?,
            initials = ?,
            position = ?,
            employment_status = ?
        WHERE id = ?
    """;

        try (Connection connection =
                     DatabaseConfig.getConnection();
             PreparedStatement ps =
                     connection.prepareStatement(sql)) {

            ps.setString(1, employee.getCode());
            ps.setString(2, employee.getInitials());
            ps.setString(3, employee.getPosition());
            ps.setString(4, employee.getEmploymentStatus());
            ps.setInt(5, employee.getId());

            ps.executeUpdate();
        }
    }
}
