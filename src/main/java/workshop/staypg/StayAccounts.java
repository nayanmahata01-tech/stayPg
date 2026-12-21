package workshop.staypg;

import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service @Transactional
class StayAccounts {
    private final StayOperations operations; private final DepositCollectionRepository collections;
    private final DepositSettlementRepository settlements; private final UtilityChargeRepository utilities;
    StayAccounts(StayOperations operations,DepositCollectionRepository collections,DepositSettlementRepository settlements,UtilityChargeRepository utilities) {
        this.operations=operations; this.collections=collections; this.settlements=settlements; this.utilities=utilities;
    }
    public record Statement(Booking stay,List<DepositCollection> collections,long received,DepositSettlement settlement,List<UtilityCharge> utilities) {}
    Statement statement(long id,String user,boolean owner) {
        var stay=operations.access(id,user,owner);
        var entries=collections.findByStayOrderById(stay);
        return new Statement(stay,entries,entries.stream().mapToLong(e->e.amount).sum(),settlements.findByStay(stay).orElse(null),
                utilities.findByStayOrderByIdDesc(stay));
    }
    void collect(long id,String owner,int amount,UUID token) {
        var stay=operations.access(id,owner,true);
        if(collections.existsByStayAndRequestKey(stay,token.toString())) return;
        if(amount<=0 || settlements.findByStay(stay).isPresent()) throw new BookingConflict("Record a positive deposit before final settlement.");
        var entry=new DepositCollection(); entry.stay=stay; entry.amount=amount; entry.requestKey=token.toString();
        entry.receivedAt=LocalDateTime.now(); collections.save(entry);
    }
    public record Calculation(long received,long deducted,long refund,String items) {}
    Calculation calculate(long id,String owner,String items) {
        var account=statement(id,owner,true);
        if(account.stay.checkedOutAt==null) throw new BookingConflict("Complete checkout before final settlement.");
        if(items.length()>4000) throw new BookingConflict("Use up to 4000 characters for deductions.");
        long total=0;
        for(String line:items.lines().filter(l->!l.isBlank()).toList()) {
            String[] parts=line.strip().split("\\s+",2);
            int amount;
            try { amount=Integer.parseInt(parts[0]); }
            catch(NumberFormatException e) { throw new BookingConflict("Start each deduction with a whole rupee amount."); }
            if(parts.length!=2 || parts[1].isBlank() || amount<=0) throw new BookingConflict("Enter a positive amount and a reason for each deduction.");
            total+=amount;
        }
        if(total>account.received) throw new BookingConflict("Deductions exceed the deposit actually collected.");
        return new Calculation(account.received,total,account.received-total,items.strip());
    }
    void settle(long id,String owner,String items,long expected) {
        var stay=operations.access(id,owner,true);
        if(settlements.findByStay(stay).isPresent()) return;
        var calc=calculate(id,owner,items);
        if(calc.received()!=expected) throw new BookingConflict("The collected balance changed. Preview the calculation again.");
        var result=new DepositSettlement(); result.stay=stay; result.collected=calc.received(); result.deducted=calc.deducted();
        result.refund=calc.refund(); result.deductions=calc.items(); result.refundedAt=LocalDateTime.now(); settlements.save(result);
    }
    enum Category { Electricity, Water }
    void charge(long id,String owner,Category category,YearMonth period,int amount,String description,UUID token) {
        var stay=operations.access(id,owner,true);
        if(utilities.existsByStayAndRequestKey(stay,token.toString())) return;
        if(amount<=0 || description.isBlank() || description.length()>255) throw new BookingConflict("Provide a positive amount and a description of up to 255 characters.");
        var bill=new UtilityCharge(); bill.stay=stay; bill.category=category.name(); bill.periodStart=period.atDay(1);
        bill.amount=amount; bill.description=description.strip(); bill.requestKey=token.toString(); utilities.save(bill);
    }
    void paid(long id,long billId,String owner) {
        var stay=operations.access(id,owner,true);
        var bill=utilities.findById(billId).filter(b->b.stay.id.equals(stay.id)).orElseThrow(()->new ResponseStatusException(NOT_FOUND));
        if(bill.paidAt==null) bill.paidAt=LocalDateTime.now();
    }
}
