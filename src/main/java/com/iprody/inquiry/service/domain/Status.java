package com.iprody.inquiry.service.domain;

public enum Status {
    NEW(0),
    IN_PROGRESS(1),
    PAYMENT(2),
    PAID(3),
    REJECTED(4);

    private final int index;

    private static final boolean[][] INQUIRY_STATE_MATRIX = new boolean[][]{
            //                     TO:
            //            NEW IN_PROGRESS PAYMENT PAID REJECTED
            /* NEW */       {true, true, true, false, true},
            /* IN_PROGRESS */ {false, true, true, false, true},
            /* PAYMENT */    {false, false, true, true, true},
            /* PAID */       {false, false, false, true, false},
            /* REJECTED */   {false, false, false, false, true}
    };

    Status(final int index) {
        this.index = index;
    }

    public static boolean isValidChange(final Status from, final Status to) {
        return INQUIRY_STATE_MATRIX[from.index][to.index];
    }

}
