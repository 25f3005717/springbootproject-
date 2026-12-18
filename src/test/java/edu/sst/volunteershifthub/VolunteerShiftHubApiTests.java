package edu.sst.volunteershifthub;

import com.jayway.jsonpath.JsonPath;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import edu.sst.volunteershifthub.repository.VolunteerShiftRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:labtest;DB_CLOSE_DELAY=-1",
        "spring.jpa.show-sql=false"
})
@AutoConfigureMockMvc
class VolunteerShiftHubApiTests {

    @Autowired
    MockMvc mvc;
    @Autowired
    OrganizerProfileRepository profileRepository;
    @Autowired
    VolunteerShiftRepository shiftRepository;

    @BeforeEach
    void clean() {
        shiftRepository.deleteAll();
        profileRepository.deleteAll();
    }

    private ResultActions send(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder b,
                               String body) throws Exception {
        return mvc.perform(body == null ? b : b.contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static String profileJson(String email) {
        return """
                {"organizationName":"River Cleanup Collective","contactEmail":"%s",
                 "mission":"Organizes riverside cleanups","causes":["environment"]}
                """.formatted(email);
    }

    private static String shiftJson(long ownerId) {
        return """
                {"title":"Riverside sorting shift","description":"Saturday 09:00 at the east entrance",
                 "tags":["cleanup"],"ownerId":%d}
                """.formatted(ownerId);
    }

    private long createProfile(String email) throws Exception {
        String body = send(post("/api/profiles"), profileJson(email))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private long createShift(long ownerId) throws Exception {
        String body = send(post("/api/listings"), shiftJson(ownerId))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    @Test
    void sampleWalkThrough() throws Exception {
        long profileId = createProfile("river-team@example.test");
        long shiftId = createShift(profileId);

        send(get("/api/profiles/search?tag=ENVIRONMENT"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].contactEmail").value("river-team@example.test"));
        send(get("/api/listings/search?tag=Cleanup"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(shiftId));
        send(get("/api/listings/by-owner/" + profileId), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].ownerId").value(profileId))
                .andExpect(jsonPath("$[0].description").value("Saturday 09:00 at the east entrance"));
    }

    @Test
    void patchChangesOnlySuppliedFieldsAndIgnoresNull() throws Exception {
        long profileId = createProfile("a@example.test");

        send(patch("/api/profiles/" + profileId), "{\"mission\":\"New mission\",\"causes\":null}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mission").value("New mission"))
                .andExpect(jsonPath("$.organizationName").value("River Cleanup Collective"))
                .andExpect(jsonPath("$.contactEmail").value("a@example.test"))
                .andExpect(jsonPath("$.causes[0]").value("environment"));
    }

    @Test
    void putReplacesFullState() throws Exception {
        long profileId = createProfile("a@example.test");
        long shiftId = createShift(profileId);

        send(put("/api/listings/" + shiftId),
                "{\"title\":\"New title\",\"description\":\"Sunday 10:00\",\"tags\":[\"food\"],\"ownerId\":" + profileId + "}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(shiftId))
                .andExpect(jsonPath("$.title").value("New title"))
                .andExpect(jsonPath("$.tags[0]").value("food"));
    }

    @Test
    void duplicateEmailIsConflict() throws Exception {
        createProfile("dup@example.test");
        send(post("/api/profiles"), profileJson("DUP@example.test")).andExpect(status().isConflict());

        long other = createProfile("other@example.test");
        send(patch("/api/profiles/" + other), "{\"contactEmail\":\"dup@example.test\"}")
                .andExpect(status().isConflict());
    }

    @Test
    void invalidInputIsBadRequest() throws Exception {
        send(post("/api/profiles"),
                "{\"organizationName\":\"\",\"contactEmail\":\"not-an-email\",\"mission\":\"m\",\"causes\":[]}")
                .andExpect(status().isBadRequest());
        send(get("/api/profiles/search?tag=%20"), null).andExpect(status().isBadRequest());
        send(get("/api/profiles/abc"), null).andExpect(status().isBadRequest());
    }

    @Test
    void missingRecordsAndOwnersAreNotFound() throws Exception {
        send(get("/api/profiles/9999"), null).andExpect(status().isNotFound());
        send(get("/api/listings/9999"), null).andExpect(status().isNotFound());
        send(post("/api/listings"), shiftJson(9999)).andExpect(status().isNotFound());
        send(get("/api/listings/by-owner/9999"), null).andExpect(status().isNotFound());
    }

    @Test
    void noMatchesReturnEmptyArray() throws Exception {
        long profileId = createProfile("a@example.test");
        send(get("/api/profiles/search?tag=unknown"), null)
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        send(get("/api/listings/search?tag=unknown"), null)
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        send(get("/api/listings/by-owner/" + profileId), null)
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }
}
