package com.acs.ats.storage;

/**
 * Erreur du service de stockage — encapsule les {@code IOException} pour
 * qu'un service métier n'ait pas à connaître les particularités du support.
 */
public class StorageException extends RuntimeException {
    public StorageException(String message) {
        super(message);
    }
    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
