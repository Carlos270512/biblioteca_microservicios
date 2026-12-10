package com.biblioteca.prestamos;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class PrestamosController {
    public record Solicitud(String isbn, String miembroId) {}
    private final Map<String,Prestamo> bd = new ConcurrentHashMap<>();
    private final AtomicLong secuencia = new AtomicLong(System.currentTimeMillis());
    private final CacheRedis cache;
    public PrestamosController(CacheRedis cache) {
        this.cache = cache;
        LocalDate hoy = hoy();
        Prestamo ejemplo = new Prestamo("PRE-001", "978-3-16-148410-0", "M001", hoy.toString(), hoy.plusDays(14).toString(), null, "ACTIVO");
        bd.put(ejemplo.id(), ejemplo);
    }
    @GetMapping("/prestamos/health")
    public Map<String,String> health() { return Map.of("servicio","svc-prestamos","estado","UP"); }
    @PostMapping("/prestamos") @ResponseStatus(HttpStatus.CREATED)
    public synchronized Prestamo crear(@RequestBody Solicitud s) {
        if (vacio(s.isbn()) || vacio(s.miembroId())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"isbn y miembroId son obligatorios");
        LocalDate hoy = hoy();
        String id = "PRE-" + secuencia.updateAndGet(v -> Math.max(v+1,System.currentTimeMillis()));
        Prestamo p = new Prestamo(id,s.isbn(),s.miembroId(),hoy.toString(),hoy.plusDays(14).toString(),null,"ACTIVO");
        bd.put(id,p); return p;
    }
    @GetMapping("/prestamos/{id}")
    public synchronized Map<String,Object> consultar(@PathVariable String id) {
        Prestamo p = bd.get(id);
        if (p!=null && "ACTIVO".equals(p.estado()) && hoy().isAfter(LocalDate.parse(p.fechaDevolucionEstimada()))) {
            cache.invalidar(id);
            bd.put(id,new Prestamo(p.id(),p.isbn(),p.miembroId(),p.fechaPrestamo(),p.fechaDevolucionEstimada(),null,"ATRASADO"));
        }
        return cache.consultar(id,Prestamo.class,()->bd.get(id));
    }
    @PutMapping("/prestamos/{id}/devolver")
    public synchronized Prestamo devolver(@PathVariable String id) {
        Prestamo p = bd.get(id);
        if (p==null) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Préstamo no encontrado");
        if ("DEVUELTO".equals(p.estado())) return p;
        Prestamo nuevo = new Prestamo(p.id(),p.isbn(),p.miembroId(),p.fechaPrestamo(),p.fechaDevolucionEstimada(),hoy().toString(),"DEVUELTO");
        cache.invalidar(id); bd.put(id,nuevo); return nuevo;
    }
    private LocalDate hoy() { return LocalDate.now(ZoneId.of("America/Guayaquil")); }
    private boolean vacio(String s) { return s==null || s.isBlank(); }
}
