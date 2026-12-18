package edu.sst.volunteershifthub.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "organizer_profiles",
        uniqueConstraints = @UniqueConstraint(name = "uk_organizer_profiles_email", columnNames = "contact_email"))
public class OrganizerProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "organization_name", nullable = false, length = 120)
    private String organizationName;

    /** Contact email, stored trimmed and in lower case so the unique constraint is case-insensitive. */
    @Column(name = "contact_email", nullable = false, length = 254)
    private String email;

    @Column(nullable = false, length = 1000)
    private String mission;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "organizer_profile_causes", joinColumns = @JoinColumn(name = "profile_id"))
    @OrderColumn(name = "position")
    @Column(name = "cause", nullable = false, length = 50)
    private List<String> causes = new ArrayList<>();

    public Long getId() {
        return id;
    }

    public String getOrganizationName() {
        return organizationName;
    }

    public void setOrganizationName(String organizationName) {
        this.organizationName = organizationName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getMission() {
        return mission;
    }

    public void setMission(String mission) {
        this.mission = mission;
    }

    public List<String> getCauses() {
        return causes;
    }

    public void setCauses(List<String> newCauses) {
        this.causes.clear();
        if (newCauses != null) {
            this.causes.addAll(newCauses);
        }
    }
}
