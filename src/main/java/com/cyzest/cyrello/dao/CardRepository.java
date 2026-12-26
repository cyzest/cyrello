package com.cyzest.cyrello.dao;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CardRepository extends JpaRepository<Card, Long> {

    List<Card> findByBoardListAndArchivedOrderByPositionAscIdAsc(BoardList boardList, boolean archived);

    List<Card> findByBoardListOrderByPositionAscIdAsc(BoardList boardList);

    @Query("SELECT c FROM Card c WHERE c.boardList.board = :board AND c.archived = :archived ORDER BY c.boardList.position ASC, c.position ASC, c.id ASC")
    List<Card> findByBoardAndArchived(@Param("board") Board board, @Param("archived") boolean archived);

    @Query("SELECT c FROM Card c WHERE c.boardList.board = :board ORDER BY c.boardList.position ASC, c.position ASC, c.id ASC")
    List<Card> findAllByBoard(@Param("board") Board board);

    List<Card> findByLabelsContaining(Label label);

    long countByBoardListAndArchived(BoardList boardList, boolean archived);

}
