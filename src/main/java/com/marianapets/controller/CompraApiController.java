package com.marianapets.controller;

import com.marianapets.dao.CompraDAO;
import com.marianapets.dao.MascotaDAO;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

/** API de historial de compras asociado a cada mascota. */
@RestController
@RequestMapping("/api/mascotas/{mascotaId}/compras")
@CrossOrigin(origins = {
    "http://localhost:5173",
    "https://mariana-pets-react-production.up.railway.app"
})
public class CompraApiController {

    private final CompraDAO compraDAO = new CompraDAO();
    private final MascotaDAO mascotaDAO = new MascotaDAO();

    @GetMapping
    public List<Map<String, Object>> listar(@PathVariable int mascotaId)
            throws SQLException {
        validarMascotaId(mascotaId);
        if (mascotaDAO.buscarPorId(mascotaId) == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "No se encontró la mascota.");
        }
        return compraDAO.listarPorMascota(mascotaId);
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> registrar(
            @PathVariable int mascotaId,
            @RequestBody Map<String, Object> datos) throws SQLException {
        validarMascotaId(mascotaId);
        if (datos == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Debes enviar los datos de la compra.");
        }

        long productoId = enteroPositivo(datos.get("productoId"), "producto");
        long cantidadRecibida = enteroPositivo(datos.get("cantidad"), "cantidad");
        if (cantidadRecibida > Integer.MAX_VALUE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La cantidad supera el máximo permitido.");
        }
        int cantidad = (int) cantidadRecibida;

        try {
            Map<String, Object> compra = compraDAO.registrarCompra(
                    mascotaId, productoId, cantidad);
            compra.put("mensaje",
                    "Compra registrada y existencias actualizadas.");
            return ResponseEntity.status(HttpStatus.CREATED).body(compra);
        } catch (NoSuchElementException error) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, error.getMessage());
        } catch (IllegalStateException error) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, error.getMessage());
        }
    }

    private void validarMascotaId(int id) {
        if (id <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "El ID de mascota debe ser positivo.");
        }
    }

    private long enteroPositivo(Object valor, String campo) {
        if (valor == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El campo " + campo + " es obligatorio.");
        }
        try {
            long numero;
            if (valor instanceof Number recibido) {
                double decimal = recibido.doubleValue();
                if (!Double.isFinite(decimal) || decimal != Math.rint(decimal)) {
                    throw new NumberFormatException();
                }
                numero = recibido.longValue();
            } else {
                numero = Long.parseLong(valor.toString().trim());
            }
            if (numero <= 0) {
                throw new NumberFormatException();
            }
            return numero;
        } catch (NumberFormatException error) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El campo " + campo + " debe ser un entero positivo.");
        }
    }
}
