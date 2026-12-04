package com.logops.archfixtures.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class JpaDependent {
    @Id
    private Long id;
}
