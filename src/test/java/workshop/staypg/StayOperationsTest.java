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
    "spring.datasource.url=jdbc:h2:mem:operations", "spring.datasource.username=sa",
    "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=create-drop"
})
class StayOperationsTest {
    @Autowired WebApplicationContext context;
    @Autowired PgRepository pgs;
    @Autowired BedRepository beds;

    @Autowired StayOperations ops;
    @Autowired BookingRepository bookings;
    @Autowired RoomRepository rooms;

    @Test
    void competingTransfersAndChecklistHistory() throws Exception {
        var pg=new Pg("Transfer PG","owner","Bengaluru"); pg.rent=7500; pg.deposit=4000; pgs.save(pg);
        var room=rooms.save(new Room("201",pg));
        var first=beds.save(new Bed("201-A",room,Status.Occupied));
        var target=beds.save(new Bed("201-B",room,Status.Available));
        var second=beds.save(new Bed("201-C",room,Status.Occupied));
        var a=stay(first,"resident"); var b=stay(second,"resident2");
        ops.revise(a.id,"resident",false,true,"Desk intact",5L,"OK");
        var revisions=context.getBean(ChecklistRevisionRepository.class);
        var original=revisions.findByStayOrderByIdDesc(a).getFirst();
        ops.acknowledge(a.id,original.id,"resident",false);
        ops.acknowledge(a.id,original.id,"owner",true);
        ops.revise(a.id,"owner",true,true,"Chair fixed",6L,"Updated");
        assertEquals(2,revisions.findByStayOrderByIdDesc(a).size());
        org.junit.jupiter.api.Assertions.assertNotNull(revisions.findById(original.id).orElseThrow().residentAck);
        ops.departure(a.id,"resident",java.time.LocalDate.now().plusDays(5));
        assertEquals(Status.Occupied,beds.findById(first.id).orElseThrow().status);
        var gate=new java.util.concurrent.CyclicBarrier(2);
        try(var pool=java.util.concurrent.Executors.newFixedThreadPool(2)) {
            var results=new java.util.ArrayList<java.util.concurrent.Future<Boolean>>();
            for(var stay:java.util.List.of(a,b)) results.add(pool.submit(()->{
                gate.await();
                try { ops.transfer(stay.id,"owner",stay.bed.id,target.id,java.util.UUID.randomUUID()); return true; }
                catch(BookingConflict conflict) { return false; }
            }));
            int successes=0;
            for(var result:results) if(result.get(15,java.util.concurrent.TimeUnit.SECONDS)) successes++;
            assertEquals(1,successes);
        }
        assertEquals(Status.Occupied,beds.findById(target.id).orElseThrow().status);
        var move=context.getBean(StayTransferRepository.class).findAll().getFirst();
        ops.transfer(move.stay.id,"owner",move.sourceBed.id,move.targetBed.id,java.util.UUID.fromString(move.requestKey));
        assertEquals(1,context.getBean(StayTransferRepository.class).count());
    }

    @Test
    @org.springframework.transaction.annotation.Transactional
    void externalCashReconcilesAndReplayPreservesDates() throws Exception {
        var pg=new Pg("Accounts PG","owner","Bengaluru"); pg.rent=7500; pg.deposit=4000; pgs.save(pg);
        var room=rooms.save(new Room("301",pg)); var stay=stay(beds.save(new Bed("301-A",room,Status.Occupied)),"resident");
        var financial=context.getBean(StayAccounts.class);
        var token=java.util.UUID.randomUUID(); var month=java.time.YearMonth.now();
        financial.collect(stay.id,"owner",4000,token); financial.collect(stay.id,"owner",4000,token);
        financial.charge(stay.id,"owner",StayAccounts.Category.Electricity,month,300,"=meter, reading",token);
        financial.charge(stay.id,"owner",StayAccounts.Category.Water,month,450,"Outstanding",java.util.UUID.randomUUID());
        var bill=financial.statement(stay.id,"resident",false).utilities().stream().filter(u->u.amount==300).findFirst().orElseThrow();
        financial.paid(stay.id,bill.id,"owner"); var paid=bill.paidAt; financial.paid(stay.id,bill.id,"owner"); assertEquals(paid,bill.paidAt);
        context.getBean(RentService.class).receive("owner",stay.id,month);
        stay.checkedOutAt=java.time.LocalDateTime.now(); bookings.saveAndFlush(stay);
        var calc=financial.calculate(stay.id,"owner","500 Cabinet repair");
        assertEquals(3500,calc.refund());
        financial.settle(stay.id,"owner","500 Cabinet repair",4000); financial.settle(stay.id,"owner","500 Cabinet repair",4000);
        var mvc=MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        mvc.perform(get("/owner/statement.csv").with(user("owner").roles("OWNER")).param("pg",pg.id.toString()).param("month",month.toString()))
                .andExpect(content().string(containsString("11800,3500")))
                .andExpect(content().string(containsString("'=meter, reading")))
                .andExpect(content().string(not(containsString("Outstanding"))));
        mvc.perform(get("/owner/statement.csv").with(user("other").roles("OWNER")).param("pg",pg.id.toString()).param("month",month.toString())).andExpect(status().isNotFound());
        mvc.perform(get("/stays/"+stay.id+"/account").with(user("resident2").roles("RESIDENT"))).andExpect(status().isNotFound());
    }
    private Booking stay(Bed bed,String resident) {
        var stay=new Booking(bed,resident,java.time.LocalDate.now());
        stay.checkedInAt=java.time.LocalDateTime.now(); stay.state=Booking.State.Approved; return bookings.save(stay);
    }
}
