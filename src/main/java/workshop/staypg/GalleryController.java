package workshop.staypg;

import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.security.Principal;
import java.util.*;
import javax.imageio.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Controller
class GalleryController {
    private final PgRepository pgs;
    private final PhotoRepository photos;
    private final Path directory;
    GalleryController(PgRepository pgs, PhotoRepository photos, @Value("${staypg.photos}") String directory) {
        this.pgs=pgs; this.photos=photos; this.directory=Path.of(directory).toAbsolutePath();
    }
    private Pg owned(long id, Principal who) {
        return pgs.lockPg(id).filter(pg->pg.owner.equals(who.getName()))
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
    private static void cleanup(Path path, int outcome) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            public void afterCompletion(int status) {
                if(status==outcome) try { Files.deleteIfExists(path); }
                catch(IOException error) { org.slf4j.LoggerFactory.getLogger(GalleryController.class).warn("Photo cleanup failed",error); }
            }
        });
    }
    private String store(MultipartFile upload) throws IOException {
        if(upload.isEmpty() || upload.getSize()>5*1024*1024) throw new BookingConflict("Choose a JPEG or PNG up to 5 MiB.");
        try(var input=ImageIO.createImageInputStream(upload.getInputStream())) {
            var readers=ImageIO.getImageReaders(input);
            if(!readers.hasNext()) throw new BookingConflict("Choose a readable JPEG or PNG.");
            var reader=readers.next();
            try {
                String type=reader.getFormatName().toLowerCase(Locale.ROOT);
                if(!Set.of("jpeg","png").contains(type)) throw new BookingConflict("Only JPEG and PNG photos are accepted.");
                reader.setInput(input);
                if((long)reader.getWidth(0)*reader.getHeight(0)>12_000_000) throw new BookingConflict("Choose an image under 12 megapixels.");
                BufferedImage image=reader.read(0);
                Files.createDirectories(directory);
                Path target=directory.resolve(UUID.randomUUID()+"."+type);
                cleanup(target,TransactionSynchronization.STATUS_ROLLED_BACK);
                ImageIO.write(image,type,target.toFile());
                return target.getFileName().toString();
            } catch(javax.imageio.IIOException invalid) { throw new BookingConflict("This photo could not be decoded."); }
            finally { reader.dispose(); }
        }
    }
    @Transactional(rollbackFor=IOException.class)
    @PostMapping("/owner/pg/{id}/photos")
    String upload(@PathVariable long id, Principal who,@RequestParam MultipartFile photo,@RequestParam(defaultValue="") String caption) throws IOException {
        var pg=owned(id,who); var gallery=photos.findByPgOrderByPositionAscIdAsc(pg);
        if(gallery.size()>=10 || caption.length()>255) throw new BookingConflict("Use at most ten photos and captions up to 255 characters.");
        var item=new Photo(); item.pg=pg; item.filename=store(photo); item.caption=caption;
        item.position=gallery.size(); photos.save(item); return "redirect:/owner/pg/"+id;
    }
    enum Action { Cover, Earlier, Later, Caption, Remove }
    @Transactional @PostMapping("/owner/pg/{id}/photos/{photoId}")
    String change(@PathVariable long id,@PathVariable long photoId, Principal who,@RequestParam Action action,@RequestParam(defaultValue="") String caption) {
        var gallery=photos.findByPgOrderByPositionAscIdAsc(owned(id,who));
        var item=gallery.stream().filter(p->p.id.equals(photoId)).findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
        int index=gallery.indexOf(item);
        switch(action) {
            case Remove -> { gallery.remove(item); photos.delete(item); cleanup(directory.resolve(item.filename),TransactionSynchronization.STATUS_COMMITTED); }
            case Cover -> { gallery.remove(item); gallery.add(0,item); }
            case Earlier -> Collections.swap(gallery,index,Math.max(0,index-1));
            case Later -> Collections.swap(gallery,index,Math.min(gallery.size()-1,index+1));
            case Caption -> {
                if(caption.length()>255) throw new BookingConflict("Caption allows 255 characters.");
                item.caption=caption;
            }
        }
        for(int i=0;i<gallery.size();i++) gallery.get(i).position=i;
        return "redirect:/owner/pg/"+id;
    }
    @GetMapping("/photos/{id}") @ResponseBody
    ResponseEntity<FileSystemResource> image(@PathVariable long id, Principal who,jakarta.servlet.http.HttpServletRequest request) {
        var item=photos.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
        if(request.isUserInRole("OWNER") && !item.pg.owner.equals(who.getName())) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return ResponseEntity.ok().contentType(item.filename.endsWith(".png")?MediaType.IMAGE_PNG:MediaType.IMAGE_JPEG)
                .body(new FileSystemResource(directory.resolve(item.filename)));
    }
}
