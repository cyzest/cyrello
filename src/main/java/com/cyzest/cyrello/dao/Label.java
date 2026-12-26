package com.cyzest.cyrello.dao;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.persistence.*;

@Getter
@Setter
@Entity
@NoArgsConstructor
@AllArgsConstructor
public class Label {

    @Id
    @GeneratedValue
    private Long id;

    @Column(length = 50)
    private String name;

    @Column(nullable = false, length = 20)
    private String color;

    @ManyToOne(optional = false)
    @JoinColumn(name = "BOARD_ID")
    private Board board;

}
