package online.wangzetong.email.resend;

public class ResendException extends RuntimeException {
    private final int status;
    private final String errorCode;

    public ResendException(int status, String errorCode, String message) {
        super(message);
        this.status = status;
        this.errorCode = errorCode;
    }

    public int getStatus() {
        return status;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
