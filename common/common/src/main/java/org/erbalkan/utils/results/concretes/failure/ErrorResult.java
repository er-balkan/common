package org.erbalkan.utils.results.concretes.failure;

import org.erbalkan.utils.results.concretes.Result;

public class ErrorResult extends Result {
    public ErrorResult() {
        super(false);
    }

    public ErrorResult(String message) {
        super(false, message);
    }
}
