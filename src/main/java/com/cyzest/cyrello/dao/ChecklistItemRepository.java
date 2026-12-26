package com.cyzest.cyrello.dao;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChecklistItemRepository extends JpaRepository<ChecklistItem, Long> {

    List<ChecklistItem> findByCardOrderByPositionAscIdAsc(Card card);

    void deleteByCard(Card card);

    void deleteByCardIn(List<Card> cards);

}
