package com.marianapets.dao;

import com.marianapets.util.Conexion;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

/** Guarda las compras realizadas para una mascota y actualiza el inventario. */
public class CompraDAO {

    public List<Map<String, Object>> listarPorMascota(int mascotaId)
            throws SQLException {
        List<Map<String, Object>> compras = new ArrayList<>();
        String sql = "SELECT id, mascota_id, mascota_nombre, propietario, "
                + "producto_id, producto_nombre, cantidad, precio_unitario, "
                + "fecha_compra FROM historial_compras "
                + "WHERE mascota_id = ? ORDER BY fecha_compra DESC, id DESC";

        try (Connection conexion = Conexion.conectar();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, mascotaId);
            try (ResultSet resultados = consulta.executeQuery()) {
                while (resultados.next()) {
                    compras.add(mapearCompra(resultados));
                }
            }
        }
        return compras;
    }

    public Map<String, Object> registrarCompra(int mascotaId,
                                                long productoId,
                                                int cantidad)
            throws SQLException {
        try (Connection conexion = Conexion.conectar()) {
            boolean autocommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);
            try {
                String mascotaNombre;
                String propietario;
                String consultaMascota = "SELECT nombre, propietario "
                        + "FROM mascotas WHERE id = ? FOR UPDATE";
                try (PreparedStatement consulta =
                             conexion.prepareStatement(consultaMascota)) {
                    consulta.setInt(1, mascotaId);
                    try (ResultSet resultado = consulta.executeQuery()) {
                        if (!resultado.next()) {
                            throw new NoSuchElementException(
                                    "No se encontró la mascota seleccionada.");
                        }
                        mascotaNombre = resultado.getString("nombre");
                        propietario = resultado.getString("propietario");
                    }
                }

                String productoNombre;
                int existencia;
                BigDecimal precio;
                String consultaProducto = "SELECT nombre, cantidad, precio "
                        + "FROM productos WHERE id = ? FOR UPDATE";
                try (PreparedStatement consulta =
                             conexion.prepareStatement(consultaProducto)) {
                    consulta.setLong(1, productoId);
                    try (ResultSet resultado = consulta.executeQuery()) {
                        if (!resultado.next()) {
                            throw new NoSuchElementException(
                                    "No se encontró el producto seleccionado.");
                        }
                        productoNombre = resultado.getString("nombre");
                        existencia = resultado.getInt("cantidad");
                        precio = resultado.getBigDecimal("precio");
                    }
                }

                if (cantidad > existencia) {
                    throw new IllegalStateException(
                            "Solo hay " + existencia
                                    + " unidades disponibles de "
                                    + productoNombre + ".");
                }

                String insertar = "INSERT INTO historial_compras "
                        + "(mascota_id, mascota_nombre, propietario, "
                        + "producto_id, producto_nombre, cantidad, "
                        + "precio_unitario) VALUES (?, ?, ?, ?, ?, ?, ?)";
                long compraId;
                try (PreparedStatement consulta = conexion.prepareStatement(
                        insertar, Statement.RETURN_GENERATED_KEYS)) {
                    consulta.setInt(1, mascotaId);
                    consulta.setString(2, mascotaNombre);
                    consulta.setString(3, propietario);
                    consulta.setLong(4, productoId);
                    consulta.setString(5, productoNombre);
                    consulta.setInt(6, cantidad);
                    consulta.setBigDecimal(7, precio);
                    consulta.executeUpdate();
                    try (ResultSet claves = consulta.getGeneratedKeys()) {
                        if (!claves.next()) {
                            throw new SQLException(
                                    "No se pudo obtener el número de la compra.");
                        }
                        compraId = claves.getLong(1);
                    }
                }

                String actualizarStock = "UPDATE productos "
                        + "SET cantidad = cantidad - ? WHERE id = ? "
                        + "AND cantidad >= ?";
                try (PreparedStatement consulta =
                             conexion.prepareStatement(actualizarStock)) {
                    consulta.setInt(1, cantidad);
                    consulta.setLong(2, productoId);
                    consulta.setInt(3, cantidad);
                    if (consulta.executeUpdate() != 1) {
                        throw new IllegalStateException(
                                "No hay existencias suficientes para registrar "
                                        + "esta compra.");
                    }
                }

                conexion.commit();
                Map<String, Object> compra = new LinkedHashMap<>();
                compra.put("id", compraId);
                compra.put("mascota_id", mascotaId);
                compra.put("mascota_nombre", mascotaNombre);
                compra.put("propietario", propietario);
                compra.put("producto_id", productoId);
                compra.put("producto_nombre", productoNombre);
                compra.put("cantidad", cantidad);
                compra.put("precio_unitario", precio);
                compra.put("existencias_restantes", existencia - cantidad);
                return compra;
            } catch (SQLException | RuntimeException error) {
                conexion.rollback();
                throw error;
            } finally {
                conexion.setAutoCommit(autocommitOriginal);
            }
        }
    }

    private Map<String, Object> mapearCompra(ResultSet resultados)
            throws SQLException {
        Map<String, Object> compra = new LinkedHashMap<>();
        compra.put("id", resultados.getLong("id"));
        compra.put("mascota_id", resultados.getObject("mascota_id"));
        compra.put("mascota_nombre", resultados.getString("mascota_nombre"));
        compra.put("propietario", resultados.getString("propietario"));
        compra.put("producto_id", resultados.getObject("producto_id"));
        compra.put("producto_nombre", resultados.getString("producto_nombre"));
        compra.put("cantidad", resultados.getInt("cantidad"));
        compra.put("precio_unitario",
                resultados.getBigDecimal("precio_unitario"));
        Timestamp fecha = resultados.getTimestamp("fecha_compra");
        compra.put("fecha_compra",
                fecha == null ? null : fecha.toLocalDateTime().toString());
        return compra;
    }
}
