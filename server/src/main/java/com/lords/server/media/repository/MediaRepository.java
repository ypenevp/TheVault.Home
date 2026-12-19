package com.lords.server.media.repository;

import com.lords.server.home.entity.Home;
import com.lords.server.media.entity.Media;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;


public interface MediaRepository extends JpaRepository<Media, Long> {

    @Query("SELECT m.home.id FROM Media m WHERE m.id = :mediaId")
    Optional<Long> findHomeIdById(@Param("mediaId") Long mediaId);

    Page<Media> findAllByHome(Home home, Pageable pageable);

    List<Media> findAllByHomeOrderByIdAsc(Home home);

    Page<Media> findAllByHomeAndMimeTypeStartingWith(Home home, String mimeTypePrefix, Pageable pageable);
    void deleteAllByHome(Home home);
}
