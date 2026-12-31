package edu.itc.salesreport.ingest;

public final class InvalidRowException extends Exception {
    public InvalidRowException(String message) {
        super(message);
    }
}
