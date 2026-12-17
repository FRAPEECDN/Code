package com.fp.resttestclient.exception;

/**
 * Indicates that a requested record identifier is not present in the database.
 */
public class RecordNotFoundException extends RuntimeException {
    public RecordNotFoundException(long id) {
        super("Record not found: " + id);
    }
}
