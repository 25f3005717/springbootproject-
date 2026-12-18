package edu.sst.volunteershifthub.repository;

import edu.sst.volunteershifthub.entity.OrganizerProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OrganizerProfileRepository extends JpaRepository<OrganizerProfile, Long> {

    /** Check whether a contact email is already used (case-insensitive). */
    Optional<OrganizerProfile> findByEmailIgnoreCase(String email);

    /** Profiles having the complete cause tag, ignoring case; each profile is returned once. */
    @Query("""
            select distinct p from OrganizerProfile p
            join p.causes c
            where lower(c) = lower(:tag)
            order by p.id
            """)
    List<OrganizerProfile> findDistinctByTag(@Param("tag") String tag);
}
