package com.cyzest.cyrello.dao;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommentRepository extends JpaRepository<Comment, Long> {

    List<Comment> findByCardOrderByRegisterDateDescIdDesc(Card card);

    void deleteByCard(Card card);

    void deleteByCardIn(List<Card> cards);

}
