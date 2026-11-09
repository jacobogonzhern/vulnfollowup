package com.vulnfollowup.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Tabla role. Los ids son fijos (1, 2, 3), por eso no hay @GeneratedValue. */
@Entity
@Table(name = "role")
public class Role {

    @Id
    private Short id; // SMALLINT en la base de datos -> Short en Java

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10, unique = true)
    private RoleName name;

    public Role() {
        // JPA necesita un constructor vacío (y así también podemos crear objetos con new)
    }

    public Short getId() { return id; }
    public void setId(Short id) { this.id = id; }

    public RoleName getName() { return name; }
    public void setName(RoleName name) { this.name = name; }
}
