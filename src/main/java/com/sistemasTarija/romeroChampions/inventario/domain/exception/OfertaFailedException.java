package com.sistemasTarija.romeroChampions.inventario.domain.exception;

public class OfertaFailedException extends RuntimeException {
    private final boolean permisoDenegado;

    public OfertaFailedException(String message) {
        this(message, false);
    }

    public OfertaFailedException(String message, boolean permisoDenegado) {
        super(message);
        this.permisoDenegado = permisoDenegado;
    }

    public boolean isPermisoDenegado() {
        return permisoDenegado;
    }
}
