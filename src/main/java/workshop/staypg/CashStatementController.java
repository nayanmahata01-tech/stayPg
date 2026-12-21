package workshop.staypg;

import java.security.Principal;
import java.time.*;
import java.util.*;
import org.springframework.http.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
class CashStatementController {
    private final PropertyService properties; private final RentRepository rent; private final UtilityChargeRepository utilities;
    private final DepositCollectionRepository deposits; private final DepositSettlementRepository settlements;
    CashStatementController(PropertyService properties,RentRepository rent,UtilityChargeRepository utilities,DepositCollectionRepository deposits,DepositSettlementRepository settlements) {
        this.properties=properties; this.rent=rent; this.utilities=utilities; this.deposits=deposits; this.settlements=settlements;
    }
    record Row(LocalDateTime date,String category,Booking stay,String description,long in,long out) {}
    @GetMapping("/owner/statement.csv") @Transactional(readOnly=true)
    ResponseEntity<String> csv(@RequestParam long pg,@RequestParam YearMonth month,Principal who) {
        Pg property=properties.owned(who.getName(),pg); var start=month.atDay(1).atStartOfDay(); var end=start.plusMonths(1);
        List<Row> rows=new ArrayList<>();
        for(var r:rent.findByBookingBedRoomPgAndReceivedAtGreaterThanEqualAndReceivedAtLessThan(property,start,end))
            rows.add(new Row(r.receivedAt,"Rent",r.booking,"Billing month "+YearMonth.from(r.month),r.amount,0));
        for(var u:utilities.findByStayBedRoomPgAndPaidAtGreaterThanEqualAndPaidAtLessThan(property,start,end))
            rows.add(new Row(u.paidAt,u.category,u.stay,u.description,u.amount,0));
        for(var d:deposits.findByStayBedRoomPgAndReceivedAtGreaterThanEqualAndReceivedAtLessThan(property,start,end))
            rows.add(new Row(d.receivedAt,"Deposit collection",d.stay,"",d.amount,0));
        for(var s:settlements.findByStayBedRoomPgAndRefundedAtGreaterThanEqualAndRefundedAtLessThan(property,start,end))
            rows.add(new Row(s.refundedAt,"Deposit refund",s.stay,s.deductions,0,s.refund));
        rows.sort(Comparator.comparing(Row::date));
        StringBuilder csv=new StringBuilder("Date,Category,Stay,Resident,Property,Description,Money in (INR),Money out (INR)\r\n");
        long incoming=0,outgoing=0;
        for(var r:rows) {
            csv.append(r.date).append(',').append(field(r.category)).append(',').append(r.stay.id).append(',')
                .append(field(r.stay.applicant)).append(',').append(field(property.label)).append(',').append(field(r.description))
                .append(',').append(r.in).append(',').append(r.out).append("\r\n");
            incoming+=r.in; outgoing+=r.out;
        }
        csv.append(",Total,,,,,").append(incoming).append(',').append(outgoing).append("\r\n");
        return ResponseEntity.ok().header("Content-Disposition","attachment; filename=staypg-"+pg+"-"+month+".csv")
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8")).body(csv.toString());
    }
    static String field(String value) {
        String stripped=value.stripLeading();
        if(!stripped.isEmpty() && "=+-@".indexOf(stripped.charAt(0))>=0 || value.startsWith("\t") || value.startsWith("\r") || value.startsWith("\n")) value="'"+value;
        return "\""+value.replace("\"","\"\"")+"\"";
    }
}
