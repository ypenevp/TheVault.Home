package com.lords.server.album.repository;

import com.lords.server.album.entity.Album;
import com.lords.server.home.entity.Home;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import org.springframework.data.domain.Pageable;

import java.util.Optional;

public interface AlbumRepository extends JpaRepository<Album, Long> {
    Page<Album> findAllByHome(Home home, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Album a WHERE a.id = :albumId")
    Optional<Album> findByIdForUpdate(@Param("albumId") Long albumId);
}
