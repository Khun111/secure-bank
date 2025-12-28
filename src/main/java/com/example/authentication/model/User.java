package com.example.authentication.model;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;


import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Data;


@Entity
@Table(name = "users")
@Data
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private String fullName;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(nullable = true)
    private String address;

    
    @Column(nullable = false)
    private Tier tier = Tier.ONE;

    @Column(nullable = true)
    private Tier requestedTier;

    @Column(nullable = false)
    private Role role = Role.USER;

    @Column(nullable = false)
    private boolean verified = false;

    @Column(nullable = false)
    private boolean authorizeTier = false;

    @Column(nullable = true, unique = true, length = 11)
    private String bvn;

    @Column(nullable = true, unique = true, length = 11)
    private String nin;

    @OneToOne(mappedBy = "user", cascade = CascadeType.ALL, fetch = FetchType.LAZY, optional = true)
    private CommercialAccount commercialAccount;

    @CreationTimestamp
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;

    @Column(nullable = true, columnDefinition = "TEXT")
    private String utilityBill;

    @Column(nullable = true, columnDefinition = "TEXT")
    private String passportPhoto;

    // @OneToOne(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    // @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    // private ApproverProfile approverProfile;
    
    public enum Tier {
    ONE,
    TWO,
    THREE,
}

    public enum Role {
        USER,
        ADMIN,
        APPROVER
    }

}