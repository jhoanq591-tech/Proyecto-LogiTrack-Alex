package com.logitrack.exception;

public class StockInsuficienteException extends ReglaNegocioException {

    public StockInsuficienteException(String producto, String bodega, int disponible, int solicitado) {
        super("Stock insuficiente de '" + producto + "' en la bodega '" + bodega
                + "': disponible " + disponible + ", solicitado " + solicitado);
    }
}
