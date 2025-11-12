package org.erbalkan.utils.results.concretes.success;

import org.erbalkan.utils.results.concretes.DataResult;

public class SuccessDataResult<T> extends DataResult<T> {
    public SuccessDataResult(T data) {
        super(data, true);
    }

    public SuccessDataResult(T data, String message) {
        super(data, true, message);
    }
}
