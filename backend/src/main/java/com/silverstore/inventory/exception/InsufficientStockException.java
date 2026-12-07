package com.silverstore.inventory.exception;

import com.silverstore.common.exception.BusinessException;

public class InsufficientStockException extends BusinessException {
    public InsufficientStockException(Long variantId, int requested, int available) {
        super("INSUFFICIENT_STOCK", "Existencia insuficiente para la variante " + variantId
                + ": solicitado " + requested + ", disponible " + available);
    }
}
