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
    "spring.datasource.url=jdbc:h2:mem:discovery", "spring.datasource.username=sa",
    "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=create-drop"
})
class DiscoveryTest {
    @Autowired WebApplicationContext context;
    @Autowired PgRepository pgs;
    @Autowired BedRepository beds;

    @Test
    @org.springframework.transaction.annotation.Transactional
    void noticesRequireActiveStayInTheirSpecificProperty() throws Exception {
        var mvc=MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        var pg=pgs.findByOwnerAndLabel("owner","Garden PG").orElseThrow();
        var foreign=pgs.save(new Pg("Elsewhere","other","Bengaluru"));
        var repo=context.getBean(NoticeRepository.class);
        for(var property:java.util.List.of(pg,foreign)) {
            var notice=new Notice(); notice.pg=property; notice.message="News for "+property.label; notice.active=true; repo.save(notice);
        }
        var stay=new Booking(beds.findByRoomPgOrderByRoomLabelAscLabelAsc(pg).getFirst(),"reader",java.time.LocalDate.now());
        stay.checkedInAt=java.time.LocalDateTime.now(); stay.state=Booking.State.Approved;
        context.getBean(BookingRepository.class).saveAndFlush(stay);
        var reader=user("reader").roles("RESIDENT");
        mvc.perform(get("/resident/notices").with(reader)).andExpect(content().string(containsString("News for Garden PG")))
                .andExpect(content().string(not(containsString("News for Elsewhere"))));
        var own=repo.findByPgOwnerOrderByIdDesc("owner").getFirst();
        mvc.perform(post("/owner/notices/"+own.id+"/expire").with(user("owner").roles("OWNER")).with(csrf()))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get("/resident/notices").with(reader)).andExpect(content().string(not(containsString("News for Garden PG"))));
    }

    @Test
    void detailsFiltersGallerySavedAndVisit() throws Exception {
        var mvc=MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        var owner=user("owner").roles("OWNER"); var resident=user("resident").roles("RESIDENT");
        var pg=pgs.findByOwnerAndLabel("owner","Garden PG").orElseThrow();
        String path="/resident/pg/"+pg.id, edit="/owner/pg/"+pg.id;
        mvc.perform(get(path).with(resident)).andExpect(content().string(containsString("No photos yet")));
        mvc.perform(post(edit+"/details").with(owner).with(csrf()).param("address","Main Road")
                .param("description","Quiet").param("landmark","Park").param("houseRules","Quiet evenings").param("wifi","true")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/resident/search").with(resident).param("wifi","true").param("sharing","3")).andExpect(content().string(containsString("101-C")));
        mvc.perform(get("/resident/search").with(resident).param("parking","true")).andExpect(content().string(not(containsString("101-C"))));
        mvc.perform(post(path+"/save").with(resident).with(csrf())).andExpect(status().is3xxRedirection());
        mvc.perform(post(path+"/save").with(resident).with(csrf())).andExpect(status().is3xxRedirection());
        assertEquals(1,context.getBean(SavedPgRepository.class).count());
        mvc.perform(get("/resident/saved").with(user("resident2").roles("RESIDENT"))).andExpect(content().string(not(containsString("Garden PG"))));
        mvc.perform(get("/resident/saved").with(resident)).andExpect(content().string(containsString("1 available beds")));
        String slot=java.time.LocalDate.now().plusDays(3)+"T15:00";
        mvc.perform(post(path+"/visit").with(resident).with(csrf()).param("slot",slot)).andExpect(status().is3xxRedirection());
        mvc.perform(post(path+"/visit").with(resident).with(csrf()).param("slot",slot)).andExpect(status().isConflict());
        var visit=context.getBean(VisitRepository.class).findAll().getFirst();
        mvc.perform(post("/owner/visits/"+visit.id).with(user("other").roles("OWNER")).with(csrf()).param("confirm","true")).andExpect(status().isNotFound());
        mvc.perform(post("/owner/visits/"+visit.id).with(owner).with(csrf()).param("confirm","true")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/resident/visits").with(resident)).andExpect(content().string(containsString("Confirmed")));
        mvc.perform(post("/resident/visits/"+visit.id+"/cancel").with(resident).with(csrf())).andExpect(status().is3xxRedirection());
        assertEquals(1,beds.countByRoomPgAndStatus(pg,Status.Available));
        mvc.perform(multipart(edit+"/photos").file("photo","fake image".getBytes()).with(owner).with(csrf())).andExpect(status().isConflict());
    }
}
