package com.lords.server.album.entity;

import com.lords.server.media.entity.Media;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@Entity
@Getter
@Setter
@Table(name = "album_images", uniqueConstraints = @UniqueConstraint(name = "uq_album_images_album_media", columnNames = {"album_id", "media_id"}))
public class AlbumImage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "album_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Album album;

    @ManyToOne
    @JoinColumn(name = "media_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Media media;

}
