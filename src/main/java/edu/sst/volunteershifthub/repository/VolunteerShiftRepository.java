package edu.sst.volunteershifthub.repository;

import edu.sst.volunteershifthub.entity.VolunteerShift;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface VolunteerShiftRepository extends JpaRepository<VolunteerShift, Long> {

    /** Listings having the complete tag, ignoring case; each listing is returned once. */
    @Query("""
            select distinct s from VolunteerShift s
            join s.tags t
            where lower(t) = lower(:tag)
            order by s.id
            """)
    List<VolunteerShift> findDistinctByTag(@Param("tag") String tag);

    /** Listings of one owner (derived from the owner.id path of the relationship). */
    List<VolunteerShift> findByOwner_Id(Long ownerId);
}
