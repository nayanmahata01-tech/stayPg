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

    @Autowired RentService rent;

    @Test
    @org.springframework.transaction.annotation.Transactional
    void monthlyRentUsesActualOccupancyAndAgreedPrice() {
        var bed = beds.findByRoomPgOwnerOrderByRoomPgLabelAscRoomLabelAscLabelAsc("owner").getFirst();
        var january = java.time.YearMonth.of(2024, 1);
        var stay = new Booking(bed, "rent-test", january.atEndOfMonth());
        stay.checkedInAt = january.atEndOfMonth().atTime(23, 59);
        stay.checkedOutAt = january.plusMonths(2).atDay(1).atStartOfDay();
        stay.state = Booking.State.Approved;
        stay.rent = 7450;
        bookings.saveAndFlush(stay);
        rent.receive("owner", stay.id, january);
        var paid = rent.rows("rent-test", january, false).getFirst();
        assertEquals(7450, paid.amount());
        org.junit.jupiter.api.Assertions.assertNotNull(paid.receivedAt());
        var due = rent.rows("rent-test", january.plusMonths(1), false).getFirst();
        assertEquals(7450, due.amount());
        org.junit.jupiter.api.Assertions.assertNull(due.receivedAt());
        org.junit.jupiter.api.Assertions.assertTrue(rent.rows("rent-test", january.plusMonths(2), false).isEmpty());
    }

    @Test
    @org.springframework.transaction.annotation.Transactional
    void myBookingsRendersRecordedStayTimesUnderTheirLabels() throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        var resident = user("display-test").roles("RESIDENT");
        var bed = beds.findByRoomPgOwnerOrderByRoomPgLabelAscRoomLabelAscLabelAsc("owner").getFirst();
        var arrival = java.time.LocalDateTime.of(2026, 12, 20, 9, 14, 27);
        var stay = new Booking(bed, "display-test", arrival.toLocalDate());
        stay.state = Booking.State.Approved;
        stay.checkedInAt = arrival;
        bookings.saveAndFlush(stay);
        mvc.perform(get("/resident/bookings").with(resident))
                .andExpect(content().string(containsString("Check-in date: 2026-12-20 09:14:27")))
                .andExpect(content().string(containsString("Checkout date: \u2014")));

        stay.checkedOutAt = arrival.plusMinutes(8).plusSeconds(4);
        bookings.flush();
        mvc.perform(get("/resident/bookings").with(resident))
                .andExpect(content().string(containsString("Check-in date: 2026-12-20 09:14:27")))
                .andExpect(content().string(containsString("Checkout date: 2026-12-20 09:22:31")));
    }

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
        for (long incomplete : new long[]{initial.id, a.id}) {
            mvc.perform(post("/resident/bookings/"+incomplete+"/review").with(first).with(csrf()).param("stars","4"))
                    .andExpect(status().isConflict());
        }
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
        mvc.perform(post("/resident/maintenance").with(first).with(csrf()).param("stay",a.id.toString())
                .param("category","Plumbing").param("title","Tap repair").param("description","Dripping tap")).andExpect(status().is3xxRedirection());
        mvc.perform(post("/owner/pg/"+a.bed.room.pg.id+"/details").with(owner).with(csrf())
                .param("address","Main Road").param("landmark","").param("description","").param("houseRules","")
                .param("rent","8400").param("deposit","5500")).andExpect(status().is3xxRedirection());
        assertEquals(8000,bookings.findById(a.id).orElseThrow().rent);
        assertEquals(5000,bookings.findById(a.id).orElseThrow().deposit);
        var ticket=context.getBean(TicketRepository.class).findAll().getFirst();
        mvc.perform(post("/owner/maintenance/"+ticket.id).with(foreign).with(csrf()).param("target","In progress")).andExpect(status().isNotFound());
        mvc.perform(post("/owner/maintenance/"+ticket.id).with(owner).with(csrf()).param("target","In progress")).andExpect(status().is3xxRedirection());
        mvc.perform(post("/owner/maintenance/"+ticket.id).with(owner).with(csrf()).param("target","Resolved").param("note","Repaired")).andExpect(status().is3xxRedirection());
        mvc.perform(post("/owner/notices").with(owner).with(csrf()).param("pg",a.bed.room.pg.id.toString()).param("message","Water timing")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/resident/notices").with(first)).andExpect(content().string(containsString("Water timing")));
        mvc.perform(get("/resident/notices").with(second)).andExpect(content().string(not(containsString("Water timing"))));
        rent.receive("owner",a.id,java.time.YearMonth.now());
        var receipt=context.getBean(RentRepository.class).findAll().getFirst();
        mvc.perform(get("/receipts/"+receipt.id).with(foreign)).andExpect(status().isNotFound());
        String review="/resident/bookings/"+a.id+"/review";
        mvc.perform(post(review).with(first).with(csrf()).param("stars","5")).andExpect(status().isConflict());
        mvc.perform(get("/owner/overview").with(owner)).andExpect(content().string(containsString("8000")));
        mvc.perform(get("/owner/overview").with(foreign).param("pg",a.bed.room.pg.id.toString())).andExpect(status().isNotFound());
        String checkout = ownerPath + a.id + "/check-out";
        mvc.perform(get("/owner/residents").with(owner)).andExpect(content().string(containsString(checkout)));
        mvc.perform(post(checkout).with(foreign).with(csrf())).andExpect(status().isNotFound());
        mvc.perform(post(checkout).with(owner).with(csrf())).andExpect(redirectedUrl("/owner/residents"));
        var departure = bookings.findById(a.id).orElseThrow().checkedOutAt;
        org.junit.jupiter.api.Assertions.assertNotNull(departure);
        assertEquals(Status.Available, beds.findById(bed).orElseThrow().status);
        mvc.perform(get("/owner/residents").with(owner)).andExpect(content().string(not(containsString("101-C"))));
        mvc.perform(get("/resident/bookings").with(first))
                .andExpect(content().string(containsString("Checked out")))
                .andExpect(content().string(containsString("Check-in date: " + arrival.toLocalDate())))
                .andExpect(content().string(containsString("Checkout date: " + departure.toLocalDate())));
        mvc.perform(get("/resident/search").with(second)).andExpect(content().string(containsString("101-C")));
        mvc.perform(post(create).with(second).with(csrf()).param("moveIn", today)).andExpect(status().is3xxRedirection());
        var next = bookings.findByApplicantOrderByIdDesc("resident2").getFirst();
        mvc.perform(post(ownerPath + next.id).with(owner).with(csrf()).param("decision", "Approve"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(post(checkout).with(owner).with(csrf())).andExpect(redirectedUrl("/owner/residents"));
        assertEquals(Status.Reserved, beds.findById(bed).orElseThrow().status);
        mvc.perform(post(ownerPath + next.id + "/check-in").with(owner).with(csrf())).andExpect(redirectedUrl("/owner/beds"));
        mvc.perform(post(checkout).with(owner).with(csrf())).andExpect(redirectedUrl("/owner/residents"));
        assertEquals(Status.Occupied, beds.findById(bed).orElseThrow().status);
        mvc.perform(get("/resident/notices").with(first)).andExpect(content().string(not(containsString("Water timing"))));
        mvc.perform(get("/resident/maintenance").with(first)).andExpect(content().string(containsString("Repaired")));
        mvc.perform(get("/resident/maintenance").with(second)).andExpect(content().string(not(containsString("Tap repair"))));
        var pdf=mvc.perform(get("/receipts/"+receipt.id).with(first)).andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        try(var doc=org.apache.pdfbox.Loader.loadPDF(pdf)) {
            String text=new org.apache.pdfbox.text.PDFTextStripper().getText(doc);
            org.junit.jupiter.api.Assertions.assertTrue(text.contains("\u20b98000"));
        }
        mvc.perform(get("/receipts/"+receipt.id).with(second)).andExpect(status().isNotFound());
        mvc.perform(post(review).with(second).with(csrf()).param("stars","5")).andExpect(status().isNotFound());
        mvc.perform(post(review).with(first).with(csrf()).param("stars","4")).andExpect(status().is3xxRedirection());
        mvc.perform(post(review).with(first).with(csrf()).param("stars","5").param("comment","Quiet room")).andExpect(status().is3xxRedirection());
        assertEquals(1,context.getBean(ReviewRepository.class).count());
        mvc.perform(get("/resident/pg/"+a.bed.room.pg.id).with(first)).andExpect(content().string(containsString("5.0 / 5 from 1 review")));
        assertEquals(departure, bookings.findById(a.id).orElseThrow().checkedOutAt);
        mvc.perform(get("/owner/residents").with(owner)).andExpect(content().string(containsString("resident2 / Bed 101-C")));
    }
}
