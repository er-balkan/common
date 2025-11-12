package org.erbalkan.utils.results.concretes.success;

import org.erbalkan.utils.results.concretes.Result;

public class SuccessResult extends Result{
    public SuccessResult() {
        super(true);
    }

    public SuccessResult(String message) {
        super(true, message);
    }
}
