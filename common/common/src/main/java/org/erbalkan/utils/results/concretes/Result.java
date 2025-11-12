package org.erbalkan.utils.results.concretes;

import org.erbalkan.utils.results.abstracts.IResult;

public class Result implements IResult {

    private final boolean isSuccess;
    private String message;

    public Result(boolean isSuccess){
        this.isSuccess = isSuccess;
    }
    public Result(boolean isSuccess, String message){
        this.isSuccess = isSuccess;
        this.message = message;
    }

    @Override
    public boolean isSuccess() {return this.isSuccess;}
    @Override
    public String getMessage() {return this.message;}
}
