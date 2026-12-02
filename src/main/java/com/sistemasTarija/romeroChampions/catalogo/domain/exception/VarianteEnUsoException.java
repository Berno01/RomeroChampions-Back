package com.sistemasTarija.romeroChampions.catalogo.domain.exception;

/**
 * Se intenta quitar una talla o color cuyas variantes tienen stock, ingresos o ventas.
 * Se responde 409 con un mensaje legible para el usuario.
 */
public class VarianteEnUsoException extends RuntimeException {
    public VarianteEnUsoException(String message) {
        super(message);
    }
}
