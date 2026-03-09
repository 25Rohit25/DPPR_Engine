package com.dppr.common.exception;

public class LedgerImbalanceException extends RuntimeException {

    private final String transactionId;

    public LedgerImbalanceException(String message, String transactionId) {
        super(message);
        this.transactionId = transactionId;
    }

    public String getTransactionId() {
        return transactionId;
    }
}
