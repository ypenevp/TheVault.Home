ALTER TABLE album_images DROP CONSTRAINT IF EXISTS fk_album_images_media;
ALTER TABLE album_images
    ADD CONSTRAINT fk_album_images_media
        FOREIGN KEY (media_id) REFERENCES media(id) ON DELETE CASCADE;

DELETE FROM album_images ai
WHERE EXISTS (
    SELECT 1 FROM album_images existing
    WHERE existing.album_id = ai.album_id
        AND existing.media_id = ai.media_id
        AND existing.id < ai.id
);

ALTER TABLE album_images
    ADD CONSTRAINT uq_album_images_album_media UNIQUE (album_id, media_id);

DELETE FROM home_members hm
WHERE EXISTS (
    SELECT 1 FROM homes h
    WHERE h.id = hm.home_id AND h.owner = hm.user_id
);

DELETE FROM home_members hm
WHERE EXISTS (
    SELECT 1 FROM home_members existing
    WHERE existing.home_id = hm.home_id
        AND existing.user_id = hm.user_id
        AND existing.id < hm.id
);

ALTER TABLE home_members
    ADD CONSTRAINT uq_home_members_home_user UNIQUE (home_id, user_id);
