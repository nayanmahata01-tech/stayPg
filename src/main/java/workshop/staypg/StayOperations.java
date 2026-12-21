package workshop.staypg;

import java.util.*;
import java.time.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service @Transactional
class StayOperations {
    private final BedRepository beds;
    private final BookingRepository bookings;
    private final RentRepository payments;
    private final ChecklistRevisionRepository checklists;
    private final StayTransferRepository transfers;
    private final VacancyService events;
    StayOperations(BedRepository beds,BookingRepository bookings,RentRepository payments,ChecklistRevisionRepository checklists,
                   StayTransferRepository transfers,VacancyService events) {
        this.beds=beds; this.bookings=bookings; this.payments=payments; this.checklists=checklists; this.transfers=transfers; this.events=events;
    }
    Booking access(long id,String user,boolean owner) {
        return (owner?bookings.lockOwnedBooking(id,user):bookings.lockResidentBooking(id,user))
                .filter(b->b.checkedInAt!=null).orElseThrow(()->new ResponseStatusException(NOT_FOUND));
    }
    static void active(Booking stay) {
        if(stay.checkedInAt==null || stay.checkedOutAt!=null) throw new BookingConflict("This stay is not active.");
    }
    void revise(long id,String user,boolean owner,boolean keys,String furniture,Long meter,String notes) {
        var stay=access(id,user,owner); active(stay);
        if(furniture.isBlank() || furniture.length()>255 || (meter!=null && meter<0) || notes.length()>255)
            throw new BookingConflict("Enter furniture condition and notes within 255 characters and a non-negative meter reading.");
        var revision=new ChecklistRevision(); revision.stay=stay; revision.keysReceived=keys; revision.furniture=furniture;
        revision.meter=meter; revision.notes=notes; revision.recordedAt=LocalDateTime.now(); checklists.save(revision);
    }
    void acknowledge(long id,long version,String user,boolean owner) {
        var stay=access(id,user,owner); active(stay);
        var row=checklists.findByStayOrderByIdDesc(stay).stream().findFirst().filter(r->r.id==version)
                .orElseThrow(()->new BookingConflict("Review the latest checklist before acknowledging."));
        if(owner && row.ownerAck==null) row.ownerAck=LocalDateTime.now();
        if(!owner && row.residentAck==null) row.residentAck=LocalDateTime.now();
    }
    void departure(long id,String user,LocalDate date) {
        var stay=access(id,user,false); active(stay);
        if(date!=null && date.isBefore(LocalDate.now(DiscoveryController.INDIA))) throw new BookingConflict("Choose today or a future date.");
        stay.plannedDeparture=date;
    }
    static void eligible(Booking stay,Bed source,Bed target) {
        active(stay);
        if(!stay.bed.id.equals(source.id) || source.status!=Status.Occupied || !source.room.pg.id.equals(target.room.pg.id)
                || target.status!=Status.Available) throw new BookingConflict("Refresh the stay and choose an available bed in the same PG.");
    }
    void transfer(long id,String owner,long sourceId,long targetId,UUID request) {
        Bed lower=beds.lockBed(Math.min(sourceId,targetId)).orElseThrow(()->new ResponseStatusException(NOT_FOUND));
        Bed higher=beds.lockBed(Math.max(sourceId,targetId)).orElseThrow(()->new ResponseStatusException(NOT_FOUND));
        Bed source=sourceId<targetId?lower:higher, target=sourceId<targetId?higher:lower;
        Booking stay=access(id,owner,true);
        if(transfers.findByStayAndRequestKey(stay,request.toString()).isPresent()) return;
        eligible(stay,source,target);
        payments.findByBooking(stay).forEach(RentPayment::snapshotBed);
        var row=new StayTransfer(); row.stay=stay; row.sourceBed=source; row.targetBed=target;
        row.requestKey=request.toString(); row.movedAt=LocalDateTime.now(); transfers.save(row);
        source.status=Status.Available; target.status=Status.Occupied; stay.bed=target;
        bookings.findByBedAndState(target,Booking.State.Pending).forEach(b->{b.close("Bed occupied by a transferred resident.");events.decision(b);});
        events.available(source);
    }
}
