package com.cyzest.cyrello.dao;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.persistence.*;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Getter
@Setter
@Entity
@NoArgsConstructor
@AllArgsConstructor
public class Board {

    @Id
    @GeneratedValue
    private Long id;

    @Column(nullable = false, length = 100)
    private String title;

    @Column(length = 500)
    private String description;

    @Column(nullable = false, length = 40)
    private String background = "ocean";

    @Column(nullable = false)
    private boolean starred = false;

    @Column(nullable = false)
    private boolean archived = false;

    @ManyToOne(optional = false)
    @JoinColumn(name = "OWNER_ID")
    private User owner;

    @ManyToMany
    @JoinTable(
            name = "BOARD_MEMBER",
            joinColumns = @JoinColumn(name = "BOARD_ID"),
            inverseJoinColumns = @JoinColumn(name = "USER_ID"),
            uniqueConstraints = @UniqueConstraint(columnNames = {"BOARD_ID", "USER_ID"})
    )
    private Set<User> members = new HashSet<>();

    @Column(nullable = false)
    private LocalDateTime registerDate;

    @Column(nullable = false)
    private LocalDateTime updateDate;

}
