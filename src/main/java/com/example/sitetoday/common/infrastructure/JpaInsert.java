package com.example.sitetoday.common.infrastructure;

import com.example.sitetoday.common.exception.BusinessException;
import com.example.sitetoday.common.exception.ErrorCode;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JpaInsert {
    private final EntityManager entities;

    public void insert(Object entity, ErrorCode duplicate) {
        try {
            entities.persist(entity);
            entities.flush();
        } catch (ConstraintViolationException violation) {
            if (violation.getKind() == ConstraintViolationException.ConstraintKind.UNIQUE) {
                throw new BusinessException(duplicate, violation);
            }
            throw violation;
        }
    }
}
