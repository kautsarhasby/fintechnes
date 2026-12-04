package com.fintechnes.payment_engine.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity 
@Table(name = "users")
@Getter @Setter 
@NoArgsConstructor @AllArgsConstructor 
@Builder 
public class User {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String username;

    @Column (nullable = false)
    private String passwordHash;

    @Column(unique = true, nullable = false, length = 16)
    private String identityNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;
}
