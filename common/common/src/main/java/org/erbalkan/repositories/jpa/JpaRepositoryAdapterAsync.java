package org.erbalkan.repositories.jpa;

import jakarta.persistence.EntityManager;
import org.erbalkan.entities.BaseEntity;
import org.erbalkan.repositories.IRepositoryAsync;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class JpaRepositoryAdapterAsync<T extends BaseEntity, ID extends Long>
implements IRepositoryAsync<T,ID> {

    private final EntityManager entityManager;
    private final Class<T> entityClass;
    private final ExecutorService executor;

    public JpaRepositoryAdapterAsync(EntityManager entityManager, Class<T> entityClass){
        this.entityManager = entityManager;
        this.entityClass = entityClass;
        this.executor = Executors.newFixedThreadPool(4);
    }

    @Override
    public CompletableFuture<T> saveAsync(T entity) {
        return CompletableFuture.supplyAsync(() -> {
            entityManager.getTransaction().begin();
            try {
                if (entity.getId() == null) {
                    entity.setCreatedAt(LocalDateTime.now());
                    entityManager.persist(entity);
                    entityManager.getTransaction().commit();
                    return entity;
                } else {
                    entity.setUpdatedAt(LocalDateTime.now());
                    T mergedEntity = entityManager.merge(entity);
                    entityManager.getTransaction().commit();
                    return mergedEntity;
                }
            } catch (Exception e) {
                entityManager.getTransaction().rollback();
                throw new RuntimeException(e);
            }
        }, executor);
    }
        @Override
        public CompletableFuture<Void> softDeleteByIdAsync(ID id) {
            return CompletableFuture.runAsync(() -> {
                entityManager.getTransaction().begin();
                try {
                    T entity = entityManager.find(entityClass, id);
                    if (entity != null) {
                        entity.markAsDeleted();
                        entityManager.merge(entity);
                    }
                    entityManager.getTransaction().commit();
                } catch (Exception e) {
                    entityManager.getTransaction().rollback();
                    throw new RuntimeException(e);
                }
            }, executor);
        }

    @Override
    public CompletableFuture<Void> hardDeleteByIdAsync(ID id) {
        return CompletableFuture.runAsync(() -> {
            entityManager.getTransaction().begin();
            try {
                T entity = entityManager.find(entityClass, id);
                if (entity != null) {
                    entityManager.remove(entity);
                }
                entityManager.getTransaction().commit();
            } catch (Exception e) {
                entityManager.getTransaction().rollback();
                throw new RuntimeException(e);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<T> findByIdAsync(ID id) {
        return CompletableFuture.supplyAsync(() -> {
            T entity = entityManager.find(entityClass, id);
            if (entity != null && entity.getIsActive()) {
                return entity;
            }
            return null;
        }, executor);
    }

    @Override
    public CompletableFuture<List<T>> findAllAsync() {
        return CompletableFuture.supplyAsync(() -> {
            String jpql = "SELECT e FROM " + entityClass.getSimpleName() + " e WHERE e.isActive = TRUE";
            return entityManager.createQuery(jpql, entityClass).getResultList();
        }, executor);
    }
}
