package org.erbalkan.entities;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@MappedSuperclass
// Bu sınıf table olarak olusturulmaz. Bu sınıftaki alanları miras alan entity’lere ekler.
public abstract class BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private boolean isActive = true;

    @Column(nullable = false,updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = true,updatable = true)
    private LocalDateTime updatedAt;

    @Column(nullable = true,updatable = false)
    private LocalDateTime deletedAt;

    public void markAsDeleted(){
        this.isActive = false;
        this.deletedAt = LocalDateTime.now();
    }

    // Getters
    public Long getId(){return this.id;}
    public boolean getIsActive(){return this.isActive;}
    public LocalDateTime getCreatedAt(){return this.createdAt;}
    public LocalDateTime getUpdatedAt(){return this.updatedAt;}
    public LocalDateTime getDeletedAt(){return this.deletedAt;}

    // Setters
    public void setCreatedAt(LocalDateTime createdAt){this.createdAt = createdAt;}
    public void setUpdatedAt(LocalDateTime updatedAt){this.updatedAt = updatedAt;}


}
