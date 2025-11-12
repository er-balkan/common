package org.erbalkan.utils.results.concretes;

import org.erbalkan.utils.results.abstracts.IDataResult;

public class DataResult<T> extends Result implements IDataResult<T> {

    private final T data;

    public DataResult(T data, boolean isSuccess){
        super(isSuccess);
        this.data = data;
    }
    public DataResult(T data, boolean isSuccess, String message){
        super(isSuccess,message);
        this.data = data;
    }
    @Override
    public T getData() {return this.data;}
}
