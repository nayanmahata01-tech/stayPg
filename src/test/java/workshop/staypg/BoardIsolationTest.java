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
    "spring.datasource.url=jdbc:h2:mem:board", "spring.datasource.username=sa",
    "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=create-drop"
})
class BoardIsolationTest {
    @Autowired WebApplicationContext context;
    @Autowired PgRepository pgs;
    @Autowired RoomRepository rooms;
    @Autowired BedRepository beds;
    @Autowired DemoSeed seed;

    @Test
    void boardAndUpdatesAreOwnerScoped() throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        var owner = user("owner").roles("OWNER");
        Pg other = pgs.save(new Pg("Private PG", "other", "Mumbai"));
        Room room = rooms.save(new Room("201", other));
        Bed foreign = beds.save(new Bed("Private bed", room, Status.Available));
        mvc.perform(get("/owner/beds").with(owner)).andExpect(status().isOk())
                .andExpect(content().string(containsString("101-C")))
                .andExpect(content().string(not(containsString("Private"))));
        mvc.perform(post("/owner/beds/" + foreign.id).with(owner).with(csrf()).param("status", "Occupied"))
                .andExpect(status().isNotFound());
        assertEquals(Status.Available, beds.findById(foreign.id).orElseThrow().status);
        mvc.perform(get("/owner/beds").with(user("resident").roles("RESIDENT")))
                .andExpect(status().isForbidden());
        Bed own = beds.findByRoomPgOwnerOrderByRoomPgLabelAscRoomLabelAscLabelAsc("owner").get(2);
        mvc.perform(post("/owner/beds/" + own.id).with(owner).with(csrf()).param("status", "Reserved"))
                .andExpect(redirectedUrl("/owner/beds"));
        seed.run(null);
        assertEquals(Status.Reserved, beds.findById(own.id).orElseThrow().status);
        assertEquals(4, beds.count());
    }
}
