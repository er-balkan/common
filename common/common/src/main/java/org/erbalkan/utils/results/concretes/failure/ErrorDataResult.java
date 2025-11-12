package org.erbalkan.utils.results.concretes.failure;

import org.erbalkan.utils.results.concretes.DataResult;

public class ErrorDataResult<T> extends DataResult<T> {
    public ErrorDataResult(T data) {
        super(data, false);
    }

    public ErrorDataResult(T data, String message) {
        super(data, false, message);
    }
}
