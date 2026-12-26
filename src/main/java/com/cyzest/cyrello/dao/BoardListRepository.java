package com.cyzest.cyrello.dao;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BoardListRepository extends JpaRepository<BoardList, Long> {

    List<BoardList> findByBoardAndArchivedOrderByPositionAscIdAsc(Board board, boolean archived);

    List<BoardList> findByBoardOrderByPositionAscIdAsc(Board board);

    long countByBoardAndArchived(Board board, boolean archived);

}
