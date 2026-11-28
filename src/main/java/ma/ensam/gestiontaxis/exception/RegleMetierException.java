package ma.ensam.gestiontaxis.exception;

public class RegleMetierException extends RuntimeException {

    public RegleMetierException(String message) {
        super(message);
    }

    public RegleMetierException(String message, Throwable cause) {
        super(message, cause);
    }
}