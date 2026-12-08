package com.cumt.lanim.common;

/** 文件接收结果。 */
public class FileResult {

    private final boolean success;
    private final String message;

    public FileResult(boolean success, String message) {
        this.success = success;
        this.message = message;
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }
}
