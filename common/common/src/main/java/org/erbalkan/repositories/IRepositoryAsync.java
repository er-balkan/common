package org.erbalkan.repositories;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface IRepositoryAsync<T,ID> {
    CompletableFuture<T> saveAsync(T entity);
    CompletableFuture<Void> softDeleteByIdAsync(ID id);
    CompletableFuture<Void> hardDeleteByIdAsync(ID id);
    CompletableFuture<T> findByIdAsync(ID id);
    CompletableFuture<List<T>> findAllAsync();
}
