package com.cyzest.cyrello.dao;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BoardRepository extends JpaRepository<Board, Long> {

    @Query("SELECT DISTINCT b FROM Board b LEFT JOIN b.members m " +
            "WHERE (b.owner = :user OR m = :user) AND (:includeArchived = true OR b.archived = false) " +
            "ORDER BY b.starred DESC, b.updateDate DESC")
    List<Board> findAccessibleBoards(@Param("user") User user, @Param("includeArchived") boolean includeArchived);

}
