package com.biblioteca.miembros;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class MiembrosController {
    public record Solicitud(String nombre, String email, String tipoMiembro) {}
    private final Map<String,Miembro> bd = new ConcurrentHashMap<>();
    private final AtomicInteger secuencia = new AtomicInteger(1);
    private final CacheRedis cache;
    public MiembrosController(CacheRedis cache) {
        this.cache=cache;
        Miembro ejemplo = new Miembro("M001","Carla Mendoza","carla.mendoza@uisrael.edu.ec","ESTUDIANTE","2026-01-12",0);
        bd.put(ejemplo.id(),ejemplo);
    }
    @GetMapping("/miembros/health")
    public Map<String,String> health() { return Map.of("servicio","svc-miembros","estado","UP"); }
    @GetMapping("/miembros/{id}")
    public synchronized Map<String,Object> consultar(@PathVariable String id) {
        return cache.consultar(id,Miembro.class,()->bd.get(id));
    }
    @PostMapping("/miembros") @ResponseStatus(HttpStatus.CREATED)
    public synchronized Miembro crear(@RequestBody Solicitud s) {
        if (s.nombre()==null || s.nombre().isBlank() || s.email()==null || !s.email().matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+") || s.tipoMiembro()==null)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Datos del miembro inválidos");
        String tipo=s.tipoMiembro().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("ESTUDIANTE","DOCENTE","EXTERNO").contains(tipo)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Tipo de miembro inválido");
        String id=String.format(Locale.ROOT,"M%03d",secuencia.incrementAndGet());
        Miembro m=new Miembro(id,s.nombre(),s.email(),tipo,LocalDate.now(ZoneId.of("America/Guayaquil")).toString(),0);
        bd.put(id,m); return m;
    }
}
