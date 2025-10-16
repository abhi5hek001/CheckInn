package com.example.hotel.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "managers")
public class Manager {
    @Id
    private String id;

    @Column(unique = true)
    private String username;

    private String name;
    private String email;

    @Column(name = "password_hash")
    private String passwordHash;

    public Manager() {}

    public Manager(String id, String username, String name, String email, String passwordHash) {
        this.id = id;
        this.username = username;
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
}