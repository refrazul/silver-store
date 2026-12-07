package com.silverstore.inventory.entity;

public enum MovementType {
    INITIAL(1, false),
    PURCHASE(1, false),
    RETURN(1, false),
    ADJUSTMENT_IN(1, true),
    SALE(-1, false),
    ADJUSTMENT_OUT(-1, true);

    private final int sign;
    private final boolean reasonRequired;

    MovementType(int sign, boolean reasonRequired) {
        this.sign = sign;
        this.reasonRequired = reasonRequired;
    }

    public boolean isInbound() { return sign > 0; }
    public boolean isReasonRequired() { return reasonRequired; }
}
