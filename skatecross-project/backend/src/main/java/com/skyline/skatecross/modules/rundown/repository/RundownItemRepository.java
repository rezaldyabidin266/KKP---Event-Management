package com.skyline.skatecross.modules.rundown.repository;

import com.skyline.skatecross.modules.rundown.entity.RundownItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;

@Repository
public interface RundownItemRepository extends JpaRepository<RundownItem, Long> {

    List<RundownItem> findByRundownIdOrderByStartsAtAscSequenceNoAsc(Long rundownId);

    @Query("SELECT COUNT(i) > 0 FROM RundownItem i WHERE i.rundown.id = :rundownId " +
           "AND i.assignedStaffId = :staffId " +
           "AND (:excludeItemId IS NULL OR i.id <> :excludeItemId) " +
           "AND i.startsAt < :endsAt AND i.endsAt > :startsAt")
    boolean existsStaffConflict(@Param("rundownId") Long rundownId,
                                @Param("staffId") Long staffId,
                                @Param("startsAt") OffsetDateTime startsAt,
                                @Param("endsAt") OffsetDateTime endsAt,
                                @Param("excludeItemId") Long excludeItemId);

    @Query("SELECT COUNT(i) > 0 FROM RundownItem i WHERE i.rundown.id = :rundownId " +
           "AND LOWER(TRIM(i.area)) = LOWER(TRIM(:area)) " +
           "AND (:excludeItemId IS NULL OR i.id <> :excludeItemId) " +
           "AND i.startsAt < :endsAt AND i.endsAt > :startsAt")
    boolean existsAreaConflict(@Param("rundownId") Long rundownId,
                               @Param("area") String area,
                               @Param("startsAt") OffsetDateTime startsAt,
                               @Param("endsAt") OffsetDateTime endsAt,
                               @Param("excludeItemId") Long excludeItemId);
}