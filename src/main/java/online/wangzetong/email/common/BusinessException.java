package online.wangzetong.email.common;

public class BusinessException extends RuntimeException {
    private final int code;

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    public BusinessException(String message) {
        this(ResultCode.PARAM_ERROR, message);
    }

    public int getCode() {
        return code;
    }
}
