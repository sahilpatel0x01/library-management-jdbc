package com.sahil.library.model;

import java.time.LocalDate;

public class Member {
    private int id;
    private String name;
    private String email;
    private LocalDate joinedDate;

    public Member() {
    }

    public Member(String name, String email, LocalDate joinedDate) {
        this.name = name;
        this.email = email;
        this.joinedDate = joinedDate;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public LocalDate getJoinedDate() {
        return joinedDate;
    }

    public void setJoinedDate(LocalDate joinedDate) {
        this.joinedDate = joinedDate;
    }

    @Override
    public String toString() {
        return "#%d  %s  <%s>  joined %s".formatted(id, name, email, joinedDate);
    }
}
