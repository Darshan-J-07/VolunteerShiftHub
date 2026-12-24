package edu.sst.volunteershifthub;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=${VSH_TEST_DB_URL}")
@AutoConfigureMockMvc
@Transactional
class VolunteerShiftHubApiTests {

    private static final String PROFILES = "/api/profiles";
    private static final String LISTINGS = "/api/listings";
    private static final long MISSING = Long.MAX_VALUE;

    @Autowired
    private MockMvc mvc;

    private String profile(String email) {
        return """
                {"organizationName":"River Team","email":"%s",
                 "mission":"Clean rivers","causes":["environment","ENVIRONMENT"]}
                """.formatted(email);
    }

    private String shift(long ownerId) {
        return """
                {"title":"Sorting","description":"Saturday at the entrance",
                 "causes":["cleanup","CLEANUP"],"ownerId":%d}
                """.formatted(ownerId);
    }

    private long create(String path, String body) throws Exception {
        String response = mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.parse(response).read("$.id", Long.class);
    }

    private ResultActions replace(String path, String body) throws Exception {
        return mvc.perform(put(path).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions update(String path, String body) throws Exception {
        return mvc.perform(patch(path).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void profileUpdatesPreserveIdentityAndNormalizeEmail() throws Exception {
        String email = UUID.randomUUID() + "@example.test";
        long id = create(PROFILES, profile(email.toUpperCase()));
        String path = PROFILES + "/" + id;

        mvc.perform(get(PROFILES)).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + id + ")]").isNotEmpty());
        replace(path, profile(email).replace("Clean rivers", "Sort waste"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.mission").value("Sort waste"));
        update(path, """
                {"mission":"New mission","email":null,"causes":null}
                """).andExpect(status().isOk());
        update(path, """
                {"email":"%s"}
                """.formatted(email.toUpperCase())).andExpect(status().isOk());
        replace(path, "{}").andExpect(status().isBadRequest());

        mvc.perform(get(path)).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.organizationName").value("River Team"))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.mission").value("New mission"))
                .andExpect(jsonPath("$.causes.length()").value(2));
    }

    @Test
    void duplicateEmailsRejectAllWritesAndPreserveProfile() throws Exception {
        String email = UUID.randomUUID() + "@example.test";
        create(PROFILES, profile(email));
        String original = UUID.randomUUID() + "@example.test";
        String path = PROFILES + "/" + create(PROFILES, profile(original));
        String duplicate = email.toUpperCase();

        mvc.perform(post(PROFILES).contentType(MediaType.APPLICATION_JSON).content(profile(duplicate)))
                .andExpect(status().isConflict());
        replace(path, profile(duplicate)).andExpect(status().isConflict());
        update(path, """
                {"organizationName":"Rejected","email":"%s"}
                """.formatted(duplicate)).andExpect(status().isConflict());
        mvc.perform(get(path)).andExpect(jsonPath("$.email").value(original))
                .andExpect(jsonPath("$.organizationName").value("River Team"));
    }

    @Test
    void shiftUpdatesPreserveFieldsAndAllowOwnerChanges() throws Exception {
        long first = create(PROFILES, profile(UUID.randomUUID() + "@example.test"));
        long second = create(PROFILES, profile(UUID.randomUUID() + "@example.test"));
        long id = create(LISTINGS, shift(first));
        String path = LISTINGS + "/" + id;
        String owners = LISTINGS + "/by-owner/";

        mvc.perform(get(owners + second)).andExpect(status().isOk()).andExpect(content().json("[]"));
        mvc.perform(get(LISTINGS)).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + id + ")]").isNotEmpty());
        replace(path, shift(first).replace("Saturday", "Sunday"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id));
        update(path, """
                {"title":"Packing","ownerId":null,"causes":null}
                """).andExpect(status().isOk()).andExpect(jsonPath("$.ownerId").value(first));
        replace(path, """
                {"title":"Incomplete"}
                """).andExpect(status().isBadRequest());
        update(path, """
                {"ownerId":%d}
                """.formatted(second)).andExpect(status().isOk());

        mvc.perform(get(owners + first)).andExpect(content().json("[]"));
        mvc.perform(get(owners + second)).andExpect(jsonPath("$[0].id").value(id));
        mvc.perform(get(path)).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.title").value("Packing"))
                .andExpect(jsonPath("$.description").value("Sunday at the entrance"))
                .andExpect(jsonPath("$.causes.length()").value(2))
                .andExpect(jsonPath("$.ownerId").value(second));
    }

    @Test
    void tagSearchIsExactCaseInsensitiveAndDistinct() throws Exception {
        long owner = create(PROFILES, profile(UUID.randomUUID() + "@example.test"));
        long id = create(LISTINGS, shift(owner));
        checkSearch(PROFILES, "EnViRoNmEnT", "environ", owner);
        checkSearch(LISTINGS, "ClEaNuP", "clean", id);
    }

    private void checkSearch(String path, String tag, String partial, long id) throws Exception {
        mvc.perform(get(path + "/search").param("tag", tag))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + id + ")]", hasSize(1)));
        mvc.perform(get(path + "/search").param("tag", partial))
                .andExpect(status().isOk()).andExpect(content().json("[]"));
    }

    @Test
    void missingOwnersAndRecordsReturnNotFoundWithoutChangingShift() throws Exception {
        String body = profile(UUID.randomUUID() + "@example.test");
        long owner = create(PROFILES, body);
        String path = LISTINGS + "/" + create(LISTINGS, shift(owner));

        mvc.perform(get(PROFILES + "/" + MISSING)).andExpect(status().isNotFound());
        replace(PROFILES + "/" + MISSING, body).andExpect(status().isNotFound());
        mvc.perform(get(LISTINGS + "/" + MISSING)).andExpect(status().isNotFound());
        update(LISTINGS + "/" + MISSING, "{}").andExpect(status().isNotFound());
        mvc.perform(get(LISTINGS + "/by-owner/" + MISSING)).andExpect(status().isNotFound());
        mvc.perform(post(LISTINGS).contentType(MediaType.APPLICATION_JSON).content(shift(MISSING)))
                .andExpect(status().isNotFound());
        replace(path, shift(MISSING).replace("Sorting", "Rejected")).andExpect(status().isNotFound());
        update(path, """
                {"title":"Rejected","ownerId":%d}
                """.formatted(MISSING)).andExpect(status().isNotFound());
        mvc.perform(get(path)).andExpect(jsonPath("$.title").value("Sorting"))
                .andExpect(jsonPath("$.ownerId").value(owner));
    }

    @Test
    void invalidInputsReturnBadRequest() throws Exception {
        for (String path : new String[]{PROFILES, LISTINGS}) {
            mvc.perform(get(path + "/0")).andExpect(status().isBadRequest());
            mvc.perform(get(path + "/search").param("tag", " ")).andExpect(status().isBadRequest());
            mvc.perform(get(path + "/search")).andExpect(status().isBadRequest());
            update(path + "/" + MISSING, """
                    {"causes":[]}
                    """).andExpect(status().isBadRequest());
            update(path + "/" + MISSING, """
                    {"causes":[" "]}
                    """).andExpect(status().isBadRequest());
            update(path + "/" + MISSING, """
                    {"causes":[null]}
                    """).andExpect(status().isBadRequest());
        }
        mvc.perform(get(LISTINGS + "/by-owner/-1")).andExpect(status().isBadRequest());
        replace(PROFILES + "/" + MISSING, profile("invalid")).andExpect(status().isBadRequest());
        replace(PROFILES + "/" + MISSING, profile("a@example.test").replace("River Team", " "))
                .andExpect(status().isBadRequest());
        replace(LISTINGS + "/" + MISSING, shift(-1)).andExpect(status().isBadRequest());
        replace(LISTINGS + "/" + MISSING, shift(MISSING).replace("Sorting", " ")).andExpect(status().isBadRequest());
        update(LISTINGS + "/" + MISSING, """
                {"description":" "}
                """).andExpect(status().isBadRequest());
    }
}
