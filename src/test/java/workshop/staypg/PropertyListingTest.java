package workshop.staypg;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:listings", "spring.datasource.username=sa",
    "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=create-drop"
})
class PropertyListingTest {
    @Autowired WebApplicationContext context;
    @Autowired PgRepository pgs;
    @Autowired BedRepository beds;

    @Test
    void listingAppearsInSearchAndRejectsDuplicateRooms() throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        var owner = user("owner").roles("OWNER");
        mvc.perform(post("/owner/properties").with(owner).with(csrf())
                .param("name","Sunrise PG").param("locality","BTM Layout").param("roomNumber","201")
                .param("capacity","2").param("rent","7500").param("deposit","4000"))
                .andExpect(status().is3xxRedirection());
        var pg = pgs.findByOwnerAndLabel("owner","Sunrise PG").orElseThrow();
        String path = "/owner/properties/" + pg.id + "/rooms";
        mvc.perform(post(path).with(owner).with(csrf()).param("roomNumber","201").param("capacity","2"))
                .andExpect(model().attributeHasFieldErrors("form","roomNumber"));
        mvc.perform(post(path).with(owner).with(csrf()).param("roomNumber","202").param("capacity","1"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get("/resident/search").with(user("resident").roles("RESIDENT"))
                .param("locality","BTM Layout").param("maxRent","7500"))
                .andExpect(content().string(containsString("201-A")))
                .andExpect(content().string(containsString("201-B")))
                .andExpect(content().string(containsString("202-A")))
                .andExpect(content().string(containsString("11500")));
    }

    @Test
    void signupStoresEncodedPasswordAndRejectsDuplicate() throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        var postSignup = post("/signup").with(csrf()).param("username","newowner")
                .param("password","test-password").param("role","OWNER");
        mvc.perform(postSignup).andExpect(redirectedUrl("/login?registered"));
        mvc.perform(postSignup).andExpect(model().attributeExists("nameError"));
        mvc.perform(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders
                .formLogin().user("newowner").password("test-password"))
                .andExpect(org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated().withRoles("OWNER"));
        var account = context.getBean(AccountRepository.class).findByUsername("newowner").orElseThrow();
        org.junit.jupiter.api.Assertions.assertTrue(account.passwordHash.startsWith("$2"));
    }

    @Test
    void propertyRoutesEnforceRoleAndOwnership() throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        var other = user("other").roles("OWNER");
        long id = pgs.findByOwnerAndLabel("owner","Garden PG").orElseThrow().id;
        mvc.perform(get("/owner/properties").with(other))
                .andExpect(content().string(not(containsString("Garden PG"))));
        mvc.perform(post("/owner/properties/" + id + "/rooms").with(other).with(csrf())
                .param("roomNumber","301").param("capacity","1")).andExpect(status().isNotFound());
        mvc.perform(post("/owner/properties").with(user("resident").roles("RESIDENT")).with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidListingKeepsValuesAndCreatesNothing() throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        long before = beds.count();
        mvc.perform(post("/owner/properties").with(user("owner").roles("OWNER")).with(csrf())
                .param("name","Draft").param("capacity","0").param("rent","0").param("deposit","-1"))
                .andExpect(model().attributeHasFieldErrors("form","roomNumber","locality","capacity","rent","deposit"))
                .andExpect(content().string(containsString("Draft")));
        assertEquals(before, beds.count());
        assertEquals(true, pgs.findByOwnerAndLabel("owner","Draft").isEmpty());
    }
}
