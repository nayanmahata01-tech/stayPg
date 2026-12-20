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
    "spring.datasource.url=jdbc:h2:mem:journey", "spring.datasource.username=sa",
    "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=create-drop"
})
class BookingJourneyTest {
    @Autowired WebApplicationContext context;
    @Autowired BedRepository beds;
    @Autowired BookingRepository bookings;

    @Test
    void residentsCompeteSequentiallyForTheLastBed() throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        var first = user("resident").roles("RESIDENT");
        var second = user("resident2").roles("RESIDENT");
        var owner = user("owner").roles("OWNER");
        var foreign = user("foreign").roles("OWNER");
        long bed = beds.findByRoomPgOwnerOrderByRoomPgLabelAscRoomLabelAscLabelAsc("owner").get(2).id;
        String create = "/resident/beds/" + bed + "/request";
        String residentPath = "/resident/beds/" + bed + "/bookings/";
        String ownerPath = "/owner/beds/" + bed + "/bookings/";
        String today = java.time.LocalDate.now().toString();
        mvc.perform(get("/resident/search").with(first).param("locality","indiranagar").param("maxRent","8000"))
                .andExpect(content().string(containsString("13000")));
        mvc.perform(get("/resident/search").with(first).param("maxRent","7999"))
                .andExpect(content().string(not(containsString("101-C"))));
        mvc.perform(get("/owner/bookings").with(first)).andExpect(status().isForbidden());
        mvc.perform(post(create).with(first).with(csrf()).param("moveIn", today)).andExpect(status().is3xxRedirection());
        var initial = bookings.findByApplicantOrderByIdDesc("resident").getFirst();
        mvc.perform(post(residentPath + initial.id + "/cancel").with(second).with(csrf())).andExpect(status().isNotFound());
        mvc.perform(post(residentPath + initial.id + "/cancel").with(first).with(csrf())).andExpect(status().is3xxRedirection());
        assertEquals(Booking.State.Cancelled, bookings.findById(initial.id).orElseThrow().state);
        mvc.perform(post(create).with(first).with(csrf()).param("moveIn", today)).andExpect(status().is3xxRedirection());
        mvc.perform(post(create).with(first).with(csrf()).param("moveIn", today)).andExpect(status().isConflict());
        mvc.perform(post(create).with(second).with(csrf()).param("moveIn", today)).andExpect(status().is3xxRedirection());
        var a = bookings.findByApplicantOrderByIdDesc("resident").getFirst();
        var b = bookings.findByApplicantOrderByIdDesc("resident2").getFirst();
        String checkIn = ownerPath + a.id + "/check-in";
        mvc.perform(post(checkIn).with(owner).with(csrf())).andExpect(status().isConflict());
        assertEquals(8000, a.rent);
        assertEquals(5000, a.deposit);
        assertEquals(Status.Available, beds.findById(bed).orElseThrow().status);
        mvc.perform(get("/owner/bookings").with(owner)).andExpect(content().string(containsString("resident2")));
        mvc.perform(post(ownerPath+a.id).with(foreign).with(csrf()).param("decision","Approve")).andExpect(status().isNotFound());
        mvc.perform(post(ownerPath+a.id).with(owner).with(csrf()).param("decision","Approve")).andExpect(status().is3xxRedirection());
        mvc.perform(post(ownerPath+b.id).with(owner).with(csrf()).param("decision","Approve")).andExpect(status().isConflict());
        mvc.perform(get("/resident/bookings").with(second)).andExpect(content().string(containsString("Bed reserved for another applicant.")));
        mvc.perform(post("/owner/beds/"+bed).with(owner).with(csrf()).param("status","Available")).andExpect(status().isConflict());
        assertEquals(Booking.State.Approved, bookings.findById(a.id).orElseThrow().state);
        assertEquals(Status.Reserved, beds.findById(bed).orElseThrow().status);
        mvc.perform(get("/owner/beds").with(owner)).andExpect(content().string(containsString(checkIn)));
        mvc.perform(post(checkIn).with(foreign).with(csrf())).andExpect(status().isNotFound());
        mvc.perform(post(checkIn).with(owner).with(csrf())).andExpect(redirectedUrl("/owner/beds"));
        var arrival = bookings.findById(a.id).orElseThrow().checkedInAt;
        org.junit.jupiter.api.Assertions.assertNotNull(arrival);
        mvc.perform(post(checkIn).with(owner).with(csrf())).andExpect(redirectedUrl("/owner/beds"));
        assertEquals(arrival, bookings.findById(a.id).orElseThrow().checkedInAt);
        assertEquals(Status.Occupied, beds.findById(bed).orElseThrow().status);
        mvc.perform(post("/owner/beds/"+bed).with(owner).with(csrf()).param("status","Available")).andExpect(status().isConflict());
        mvc.perform(get("/owner/residents").with(owner)).andExpect(content().string(containsString("Bed 101-C")));
        mvc.perform(get("/owner/residents").with(foreign)).andExpect(content().string(not(containsString("101-C"))));
        mvc.perform(get("/resident/bookings").with(first)).andExpect(content().string(containsString("Checked in")));
        mvc.perform(get("/resident/search").with(first)).andExpect(content().string(not(containsString("101-C"))));
    }
}
