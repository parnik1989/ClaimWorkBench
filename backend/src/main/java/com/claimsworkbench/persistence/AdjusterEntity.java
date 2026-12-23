package com.claimsworkbench.persistence;

import jakarta.persistence.*;

@Entity
@Table(name = "adjusters")
public class AdjusterEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 254)
    private String email;

    protected AdjusterEntity() {}

    public AdjusterEntity(String name,
            String email) {
        this.name = name;
        this.email = email;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
}
