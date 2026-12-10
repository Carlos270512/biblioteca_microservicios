package com.biblioteca.catalogo;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class CatalogoController {
    private final Map<String, Libro> bd = new ConcurrentHashMap<>();
    private final CacheRedis cache;
    public CatalogoController(CacheRedis cache) {
        this.cache = cache;
        Libro ejemplo = new Libro("978-3-16-148410-0", "Cien Años de Soledad", "Gabriel García Márquez", "Realismo mágico", 1967, true, 5, 3);
        bd.put(ejemplo.isbn(), ejemplo);
    }
    @GetMapping("/catalogo/health")
    public Map<String, String> health() { return Map.of("servicio", "svc-catalogo", "estado", "UP"); }
    @GetMapping("/libros/{isbn}")
    public synchronized Map<String,Object> consultar(@PathVariable String isbn) {
        return cache.consultar(isbn, Libro.class, () -> bd.get(isbn));
    }
    @PostMapping("/libros") @ResponseStatus(HttpStatus.CREATED)
    public synchronized Libro crear(@RequestBody Libro l) {
        if (vacio(l.isbn()) || vacio(l.titulo()) || vacio(l.autor()) || vacio(l.genero()) || l.anioPublicacion()==null || l.copiasTotales()==null || l.copiasDisponibles()==null || l.copiasTotales()<0 || l.copiasDisponibles()<0 || l.copiasDisponibles()>l.copiasTotales())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Datos del libro inválidos");
        if (bd.containsKey(l.isbn())) throw new ResponseStatusException(HttpStatus.CONFLICT, "ISBN existente");
        Libro nuevo = new Libro(l.isbn(), l.titulo(), l.autor(), l.genero(), l.anioPublicacion(), l.copiasDisponibles()>0, l.copiasTotales(), l.copiasDisponibles());
        cache.invalidar(nuevo.isbn()); bd.put(nuevo.isbn(), nuevo); return nuevo;
    }
    private boolean vacio(String s) { return s==null || s.isBlank(); }
}
