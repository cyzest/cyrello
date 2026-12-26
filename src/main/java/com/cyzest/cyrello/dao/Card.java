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
public class Card {

    @Id
    @GeneratedValue
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 4000)
    private String description;

    @Column(nullable = false)
    private int position;

    @Column
    private LocalDateTime dueDate;

    @Column(nullable = false)
    private boolean completed = false;

    @Column(nullable = false)
    private boolean archived = false;

    @Column(length = 20)
    private String coverColor;

    @ManyToOne(optional = false)
    @JoinColumn(name = "LIST_ID")
    private BoardList boardList;

    @ManyToOne(optional = false)
    @JoinColumn(name = "CREATOR_ID")
    private User creator;

    @ManyToMany
    @JoinTable(
            name = "CARD_ASSIGNEE",
            joinColumns = @JoinColumn(name = "CARD_ID"),
            inverseJoinColumns = @JoinColumn(name = "USER_ID"),
            uniqueConstraints = @UniqueConstraint(columnNames = {"CARD_ID", "USER_ID"})
    )
    private Set<User> assignees = new HashSet<>();

    @ManyToMany
    @JoinTable(
            name = "CARD_LABEL",
            joinColumns = @JoinColumn(name = "CARD_ID"),
            inverseJoinColumns = @JoinColumn(name = "LABEL_ID"),
            uniqueConstraints = @UniqueConstraint(columnNames = {"CARD_ID", "LABEL_ID"})
    )
    private Set<Label> labels = new HashSet<>();

    @Column(nullable = false)
    private LocalDateTime registerDate;

    @Column(nullable = false)
    private LocalDateTime updateDate;

}
