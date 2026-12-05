
package com.marianapets.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class Conexion {

    public static Connection conectar() throws SQLException {

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException(
                "No se encontró el controlador JDBC de MySQL.", e
            );
        }

        String host = System.getenv().getOrDefault(
            "MARIANA_DB_HOST", "localhost"
        );

        String puerto = System.getenv().getOrDefault(
            "MARIANA_DB_PORT", "3306"
        );

        String baseDatos = System.getenv().getOrDefault(
            "MARIANA_DB_NAME", "mariana_pets"
        );

        String usuario = System.getenv().getOrDefault(
            "MARIANA_DB_USER", "root"
        );

        String password = System.getenv("MARIANA_DB_PASSWORD");

        if (password == null || password.isBlank()) {
            throw new SQLException(
                "Falta configurar la variable MARIANA_DB_PASSWORD."
            );
        }

        String url = "jdbc:mysql://" + host + ":" + puerto + "/"
            + baseDatos
            + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";

        return DriverManager.getConnection(url, usuario, password);
    }
}
