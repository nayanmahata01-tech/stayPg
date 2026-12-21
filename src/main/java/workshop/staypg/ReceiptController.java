package workshop.staypg;

import java.io.*;
import java.nio.file.*;
import java.security.Principal;
import java.time.YearMonth;
import java.util.List;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
class ReceiptController {
    private final RentRepository payments;
    private final Path font;
    ReceiptController(RentRepository payments,@Value("${staypg.receipt-font}") String font) {
        this.payments=payments; this.font=Path.of(font);
    }
    @GetMapping("/receipts/{id}")
    ResponseEntity<byte[]> receipt(@PathVariable long id, Principal who,jakarta.servlet.http.HttpServletRequest request) throws IOException {
        var payment=payments.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
        var stay=payment.booking; var pg=stay.bed.room.pg;
        if(!(request.isUserInRole("OWNER") && pg.owner.equals(who.getName()))
                && !(request.isUserInRole("RESIDENT") && stay.applicant.equals(who.getName())))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        String reference="STAYPG-"+payment.id;
        try(var pdf=new PDDocument(); var bytes=new ByteArrayOutputStream()) {
            var page=new PDPage(); pdf.addPage(page);
            var face=PDType0Font.load(pdf,font.toFile());
            try(var text=new PDPageContentStream(pdf,page)) {
                text.beginText(); text.setFont(face,22); text.newLineAtOffset(48,735); text.showText("StayPG rent receipt");
                text.setFont(face,12); text.setLeading(23);
                for(String line:List.of("Receipt "+reference,"Resident: "+stay.applicant,"Property: "+pg.label,
                        "Room: "+(payment.receiptRoom==null?stay.bed.room.label:payment.receiptRoom),"Bed: "+(payment.receiptBed==null?stay.bed.label:payment.receiptBed),"Billing month: "+YearMonth.from(payment.month),
                        "Rent received: \u20b9"+payment.amount,"Received: "+payment.receivedAt.toString().replace('T',' '),
                        "Refundable deposit excluded.")) {
                    StringBuilder segment=new StringBuilder();
                    for(int cp : line.codePoints().toArray()) {
                        String glyph=Character.isISOControl(cp)?" ":Character.toString(cp);
                        try { face.encode(glyph); } catch(IllegalArgumentException unsupported) { glyph="?"; }
                        if(face.getStringWidth(segment.toString()+glyph)*0.012>500) {
                            text.newLine(); text.showText(segment.toString()); segment.setLength(0);
                        }
                        segment.append(glyph);
                    }
                    text.newLine(); text.showText(segment.toString());
                }
                text.endText();
            }
            pdf.save(bytes);
            return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                    .header("Content-Disposition","attachment; filename="+reference+".pdf").body(bytes.toByteArray());
        }
    }
}
